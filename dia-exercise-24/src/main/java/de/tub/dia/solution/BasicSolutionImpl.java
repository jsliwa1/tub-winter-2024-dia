package de.tub.dia.solution;

import de.tub.dia.SolutionAPI;
import de.tub.dia.enums.ErrorCode;
import de.tub.dia.enums.MatchType;
import de.tub.dia.model.Document;
import de.tub.dia.model.Query;
import de.tub.dia.model.Result;
import org.apache.commons.text.similarity.HammingDistance;
import org.apache.commons.text.similarity.LevenshteinDistance;

import java.util.*;
import java.util.function.BiPredicate;

public class BasicSolutionImpl implements SolutionAPI {

    private final HashMap<Integer, Query> activeQueriesMap = new HashMap<>();
    private final Queue<Result> resultQueue = new ArrayDeque<>();

    @Override
    public ErrorCode startQuery(int queryId, String queryStr, MatchType type, int matchDistance) {
        try {
            if (activeQueriesMap.containsKey(queryId)) {
                throw new RuntimeException("The ID of a query you're trying to create, is used already. ID: " + queryId);
            }
            Query query = new Query(queryId, queryStr, type, matchDistance);
            activeQueriesMap.put(queryId, query);
            return ErrorCode.EC_SUCCESS;
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode endQuery(int queryId) {
        if (activeQueriesMap.containsKey(queryId)) {
            activeQueriesMap.remove(queryId);
            return ErrorCode.EC_SUCCESS;
        } else {
            System.err.println("You're trying to remove a query, which is not active. ID: " + queryId);
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode matchDocument(int documentId, String content) {
        try {
            Document document = new Document(documentId, content);
            List<Integer> matchingQueriesIds = new ArrayList<>();

            for (Query query: activeQueriesMap.values()) {
                List<String> remainingSearchKeys = new ArrayList<>(query.getSearchKeys());
                BiPredicate<String, String> predicate = getBiPredicate(query);
                for (String word: document.getWords()) {
                    remainingSearchKeys.removeIf(searchKey -> predicate.test(searchKey, word));
                    if (remainingSearchKeys.isEmpty()) {
                        matchingQueriesIds.add(query.getId());
                        break;
                    }
                }
            }

            Result result = new Result();
            result.setResultInfo(documentId, matchingQueriesIds.stream().sorted().mapToInt(Integer::intValue).toArray());
            resultQueue.offer(result);
            return ErrorCode.EC_SUCCESS;
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode getNextAvailResult(Result result) {
        if (resultQueue.isEmpty()) {
            return ErrorCode.EC_NO_AVAIL_RES;
        } else {
            Result nextResult = resultQueue.poll();
            result.setResultInfo(nextResult.getDocumentId(), nextResult.getMatchingQueriesIds());
            return ErrorCode.EC_SUCCESS;
        }
    }

    private static BiPredicate<String, String> getBiPredicate(Query query) {
        BiPredicate<String, String> predicate = null;
        switch (query.getType()) {
            case MT_EXACT_MATCH -> predicate = String::equals;
            case MT_EDIT_DIST -> {
                LevenshteinDistance levDist = new LevenshteinDistance(query.getMatchDistance());
                predicate = (a, b) -> {
                    int dist = levDist.apply(a, b);
                    return dist != -1 && dist <= query.getMatchDistance();
                };
            }
            case MT_HAMMING_DIST -> {
                HammingDistance hammingDist = new HammingDistance();
                predicate = (a, b) -> a.length() == b.length() &&
                        hammingDist.apply(a, b) <= query.getMatchDistance();
            }
        }
        return predicate;
    }

}
