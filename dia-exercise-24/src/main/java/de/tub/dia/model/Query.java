package de.tub.dia.model;

import de.tub.dia.config.WordDocsLengthConfig;
import de.tub.dia.enums.MatchType;

import java.util.Arrays;
import java.util.List;

public class Query {

    private final int queryId;
    private final MatchType type;
    private final int matchDistance;
    private final List<String> searchKeys;

    public Query(int queryId, String queryStr, MatchType type, int matchDistance) {

        if (matchDistance < 0) {
            throw new RuntimeException("Distance must be a non-negative number!");
        }

        if (queryStr.length() > WordDocsLengthConfig.MAX_QUERY_LENGTH) {
            throw new RuntimeException("Query " + queryId + " exceeds maximal query length of " + WordDocsLengthConfig.MAX_QUERY_LENGTH);
        }

        this.queryId = queryId;
        this.type = type;
        this.matchDistance = matchDistance;
        this.searchKeys = Arrays.stream(queryStr.split(" ")).toList();

        if (this.searchKeys.size() > WordDocsLengthConfig.MAX_QUERY_WORDS) {
            throw new RuntimeException("Query " + queryId + " exceeds maximal number of query words " + WordDocsLengthConfig.MAX_QUERY_WORDS);
        }

        this.searchKeys.forEach(s -> {
            if (s.length() > WordDocsLengthConfig.MAX_WORD_LENGTH || s.length() < WordDocsLengthConfig.MIN_WORD_LENGTH)
                throw new RuntimeException("Incorrect searchKey length: " + s);
            }
        );
    }

    public int getId() {
        return this.queryId;
    }

    public MatchType getType() {
        return this.type;
    }

    public int getMatchDistance() {
        return this.matchDistance;
    }

    public List<String> getSearchKeys() {
        return this.searchKeys;
    }

}
