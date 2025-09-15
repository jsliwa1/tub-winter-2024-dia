package de.tub.dia.model;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.IntStream;

public class Result {

    private int documentId;
    private int numberOfMatchingQueries;
    private int[] matchingQueriesIds;

    public Result() {
        this.documentId = -1;
        this.numberOfMatchingQueries = -1;
        this.matchingQueriesIds = null;
    }

    public Result(int documentId, int[] matchingQueriesIds) {
        this.documentId = documentId;
        this.numberOfMatchingQueries = matchingQueriesIds.length;
        this.matchingQueriesIds = matchingQueriesIds;
    }

    public int getDocumentId() {
        return this.documentId;
    }

    public int[] getMatchingQueriesIds() {
        return this.matchingQueriesIds;
    }

    public int getNumberOfMatchingQueries() {
        return this.numberOfMatchingQueries;
    }

    public int[] deleteQueryIdsFromMatchingQueryIds(Set<Integer> deprecatedIds) {
        this.matchingQueriesIds = IntStream.of(this.matchingQueriesIds).filter(x -> !deprecatedIds.contains(x)).toArray();
        this.numberOfMatchingQueries = this.matchingQueriesIds.length;
        return this.matchingQueriesIds;
    }

    public void setResultInfo(int documentId, int[] matchingQueriesIds) {
        this.documentId = documentId;
        this.numberOfMatchingQueries = matchingQueriesIds.length;
        this.matchingQueriesIds = matchingQueriesIds;
    }

    public boolean equals(Result other) {
        if (other == null) return false;
        if (this.documentId != other.getDocumentId()) return false;
        return Arrays.equals(this.matchingQueriesIds, other.getMatchingQueriesIds());
    }
}
