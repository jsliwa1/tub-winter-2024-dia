package de.tub.dia;

import de.tub.dia.solution.BasicSolutionImpl;
import de.tub.dia.solution.PubSubSolutionImpl;
import de.tub.dia.enums.ErrorCode;
import de.tub.dia.enums.MatchType;
import de.tub.dia.model.Result;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.lang3.tuple.Pair;

public class Main {

    public static void main(String[] args) {
        Options options = new Options();

        options.addOption("b", "basic", false, "Flag, whether basic (true) or optimized (false) implementation should be used.");
        options.addOption("d", "document", true, "Filepath to .txt file containing queries and documents.");
        options.addOption("o", "output", true, "Filepath to .txt file, to which results will be written.");

        CommandLineParser parser = new DefaultParser();
        try {
            CommandLine cmd = parser.parse(options, args);
            SolutionAPI api;
            String documentFilepath, outputFilepath;
            if (cmd.hasOption("b")) {
                api = new BasicSolutionImpl();
            } else {
                api = new PubSubSolutionImpl();
            }
            if (cmd.hasOption("d")) {
                documentFilepath = cmd.getOptionValue("d");
            } else {
                throw new RuntimeException("A filepath to the file containing documents and queries must be provided.");
            }
            if (cmd.hasOption("o")) {
                outputFilepath = cmd.getOptionValue("o");
            } else {
                throw new RuntimeException("A filepath to the output file must be provided.");
            }
            testDriver(api, documentFilepath, outputFilepath);
        } catch (ParseException e) {
            System.err.println("An error occurred while parsing cmd arguments.");
        } catch (RuntimeException ex) {
            System.err.println(ex.getMessage());
        }
    }

    private static void testDriver(SolutionAPI api, String documentFilepath, String outputFilepath) {
        try (
                BufferedReader br = new BufferedReader(new FileReader(documentFilepath));
                BufferedWriter bw = new BufferedWriter(new FileWriter(outputFilepath))
        ) {
            List<Pair<Result, Result>> results = new ArrayList<>(10000);
            Map<ErrorCode, Integer> errorCodeCounterMap = new HashMap<>();
            errorCodeCounterMap.put(ErrorCode.EC_SUCCESS, 0);
            errorCodeCounterMap.put(ErrorCode.EC_FAIL, 0);
            errorCodeCounterMap.put(ErrorCode.EC_NO_AVAIL_RES, 0);

            System.out.println("Execution started...");

            long startTime = System.currentTimeMillis();

            String line;
            while ((line = br.readLine()) != null) {
                char action = line.charAt(0);
                switch (action) {
                    case 's' -> {
                        String[] params = line.split(" ", 6);
                        int queryId = Integer.parseInt(params[1]);
                        String queryStr = params[5];
                        int typeId = Integer.parseInt(params[2]);
                        MatchType type = typeId == 0 ? MatchType.MT_EXACT_MATCH : typeId == 1 ? MatchType.MT_HAMMING_DIST : MatchType.MT_EDIT_DIST;
                        int matchDistance = Integer.parseInt(params[3]);
                        ErrorCode ec = api.startQuery(queryId, queryStr, type, matchDistance);
                        errorCodeCounterMap.put(ec, errorCodeCounterMap.get(ec) + 1);
                    }
                    case 'm' -> {
                        String[] params = line.split(" ", 4);
                        int documentId = Integer.parseInt(params[1]);
                        ErrorCode ec = api.matchDocument(documentId, params[3]);
                        errorCodeCounterMap.put(ec, errorCodeCounterMap.get(ec) + 1);
                    }
                    case 'r' -> {
                        String[] params = line.split(" ", 4);
                        int documentId = Integer.parseInt(params[1]);
                        int[] correctResult = Arrays.stream(params[3].split(" ")).mapToInt(Integer::parseInt).sorted().toArray();
                        Result res = new Result();
                        ErrorCode ec = api.getNextAvailResult(res);
                        results.add(Pair.of(new Result(documentId, correctResult), res));
                        errorCodeCounterMap.put(ec, errorCodeCounterMap.get(ec) + 1);
                    }
                    case 'e' -> {
                        String[] params = line.split(" ", 2);
                        int queryId = Integer.parseInt(params[1]);
                        ErrorCode ec = api.endQuery(queryId);
                        errorCodeCounterMap.put(ec, errorCodeCounterMap.get(ec) + 1);
                    }
                }
            }

            long endTime = System.currentTimeMillis();
            long executionTime = endTime - startTime;

            System.out.println("Execution done, preparing output file...");

            List<Integer> incorrectlyProcessedDocumentsIds = new ArrayList<>();
            results.stream()
                    .filter(x -> ! x.getLeft().equals(x.getRight()))
                    .forEach(x -> incorrectlyProcessedDocumentsIds.add(x.getLeft().getDocumentId()));
            int correctlyProcessedDocuments = results.size() - incorrectlyProcessedDocumentsIds.size();

            bw.write("Execution time: " + executionTime + " ms.\n\n");
            bw.write("Received ErrorCodes:\n");
            bw.write("SUCCESS: " + errorCodeCounterMap.get(ErrorCode.EC_SUCCESS) + "\n");
            bw.write("FAILURE: " + errorCodeCounterMap.get(ErrorCode.EC_FAIL) + "\n");
            bw.write("NO_AVAIL_RES: " + errorCodeCounterMap.get(ErrorCode.EC_NO_AVAIL_RES) + "\n\n");
            bw.write("Correctly processed documents: " + correctlyProcessedDocuments + "\n");
            bw.write("Incorrectly processed documents: " + incorrectlyProcessedDocumentsIds.size() + "\n");
            bw.write("Incorrectly processed documents Ids: " + Arrays.toString(incorrectlyProcessedDocumentsIds.stream().mapToInt(x -> x).toArray()) + "\n\n");

            results.stream()
                    .filter(x -> incorrectlyProcessedDocumentsIds.contains(x.getLeft().getDocumentId()))
                    .forEach(x -> {
                        try {
                            bw.write("Document ID: " + x.getLeft().getDocumentId() + "\n");
                            bw.write("Expected: " + Arrays.toString(x.getLeft().getMatchingQueriesIds()) + "\n");
                            bw.write("But Got:  " + Arrays.toString(x.getRight().getMatchingQueriesIds()) + "\n\n");
                        } catch (IOException e) {
                            System.err.print(e.getMessage());
                        }
                    });

        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
    }

}