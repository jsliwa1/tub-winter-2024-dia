package de.tub.dia.pubsub;

import de.tub.dia.model.Result;
import de.tub.dia.pubsub.messages.QueryResultCollectorMessage;

import java.util.*;

public class ResultCollector {

    private int currentDocumentId = -1;
    private final Deque<Result> resultQueue = new ArrayDeque<>();
    private Map<Integer, Boolean> queryMatchingResults = new HashMap<>();
    private int queriesStillRunningCounter = 0;

    public Result getNextAvailableResult() {
        return this.resultQueue.poll();
    }

    public Optional<Result> getCopyOfResultByDocumentId(int requestedDocumentId) {
        return this.resultQueue.stream()
                .filter(x -> x.getDocumentId() == requestedDocumentId)
                .map(result -> {
                    Result copy = new Result();
                    copy.setResultInfo(result.getDocumentId(), result.getMatchingQueriesIds());
                    return copy;
                })
                .findAny();
    }

    public Map<Integer, Boolean> getQueryMatchingResults() {
        return this.queryMatchingResults;
    }

    public void setQueryMatchingResults(Set<Integer> queryMatchingResults) {
        Map<Integer, Boolean> reducedMap = new HashMap<>();
        queryMatchingResults.forEach(x -> reducedMap.put(x, null));
        this.queryMatchingResults = reducedMap;
    }

    public void setQueryMatchingResults(Map<Integer, Boolean> queryMatchingResults) {
        this.queryMatchingResults = queryMatchingResults;
    }

    public void addResultFromCacheToQueue(int documentId, Result result) {
        Result copy = new Result();
        copy.setResultInfo(documentId, result.getMatchingQueriesIds());
        this.resultQueue.offer(copy);
    }

    public void updateStateBeforeNextDocument(int nextDocumentId) {
        setNextDocumentId(nextDocumentId);
        resetQueriesStillRunningCounter();
        this.queryMatchingResults.entrySet().forEach(x -> x.setValue(null));
    }

    public void addQuery(int queryId) {
        this.queryMatchingResults.put(queryId, null);
    }

    public void removeQuery(int queryId) {
        this.queryMatchingResults.remove(queryId);
    }

    private void setNextDocumentId(int nextDocumentId) {
        this.currentDocumentId = nextDocumentId;
    }

    private void resetQueriesStillRunningCounter() {
        this.queriesStillRunningCounter = queryMatchingResults.size();
    }

    public void notifyResultCollector(QueryResultCollectorMessage message) {
        if (this.queryMatchingResults.get(message.queryId) != null) {
            throw new RuntimeException("Trying to add a result of matching a query " +
                    message.queryId + ", but it's already there: " + this.queryMatchingResults.get(message.queryId) +
                    " and the message says: " + message.isMatched);
        } else {
            this.queryMatchingResults.put(message.queryId, message.isMatched);
            if (--queriesStillRunningCounter == 0) {
                prepareNextResult();
            }
        }
    }

    private void prepareNextResult() {
        int[] matchingQueriesIds = this.queryMatchingResults.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .sorted()
                .mapToInt(Integer::intValue)
                .toArray();
        Result res = new Result();
        res.setResultInfo(this.currentDocumentId, matchingQueriesIds);
        this.resultQueue.offer(res);
    }

}
