package de.tub.dia.pubsub;

import de.tub.dia.model.Document;
import de.tub.dia.model.Result;
import de.tub.dia.pubsub.messages.CacheActivationMessage;
import de.tub.dia.pubsub.messages.EODMessage;
import de.tub.dia.pubsub.messages.Message;
import de.tub.dia.pubsub.messages.NextWordMessage;
import org.apache.commons.lang3.tuple.MutablePair;

import java.util.*;
import java.util.stream.Collectors;

public class DocumentPublisher {

    private final ResultCollector resultCollector;
    private int currentTimestamp = 0;

    private final Set<Topic> activeTopics = new HashSet<>();
    private Set<Topic> unmatchedTopics = new HashSet<>();
    private Iterator<Topic> unmatchedTopicIterator;

    private final Map<Document, MutablePair<Integer, Result>> previousDocumentsCache = new HashMap<>();
    private final Map<Integer, Set<Integer>> queriesAddedAtEachTimestamp = new HashMap<>();
    private final Set<Integer> deletedQueriesIds = new HashSet<>();

    public DocumentPublisher(ResultCollector resultCollector) {
        this.resultCollector = resultCollector;
        this.queriesAddedAtEachTimestamp.put(this.currentTimestamp, new HashSet<>());
    }

    public void notifyPublisherTopicIsDone() {
        this.unmatchedTopicIterator.remove();
    }

    public void addQuery(int queryId) {
        this.queriesAddedAtEachTimestamp.get(currentTimestamp).add(queryId);
    }

    public void markQueryAsDeleted(int queryId) {
        this.deletedQueriesIds.add(queryId);
    }

    public void incrementTimestamp() {
        this.currentTimestamp++;
        this.queriesAddedAtEachTimestamp.put(currentTimestamp, new HashSet<>());
    }

    public void updateStateBeforeNextDocument(List<Topic> addedTopics, List<Topic> deletedTopics) {
        if (! deletedTopics.isEmpty()) {
            deletedTopics.forEach(this.activeTopics::remove);
            deletedTopics.clear();
        }
        if (! addedTopics.isEmpty()) {
            this.activeTopics.addAll(addedTopics);
            addedTopics.clear();
        }
        this.unmatchedTopics = new HashSet<>(this.activeTopics);
    }

    public void publishDocument(Document document) {
        if (! previousDocumentsCache.containsKey(document)) {
            publishUnseenDocument(document);
            Optional<Result> result = resultCollector.getCopyOfResultByDocumentId(document.getDocumentId());
            if (result.isEmpty()) throw new RuntimeException("No result given to Publisher by Collector, when it should.");
            this.previousDocumentsCache.put(document, new MutablePair<>(this.currentTimestamp, result.get()));
        } else if (previousDocumentsCache.get(document).getLeft() != this.currentTimestamp) { // document in cache, but flag = FALSE
            Result cachedResult = previousDocumentsCache.get(document).getRight();
            int[] previouslyMatchedQueries = cachedResult.deleteQueryIdsFromMatchingQueryIds(this.deletedQueriesIds);

            Set<Integer> notYetCheckedQueriesIds = this.queriesAddedAtEachTimestamp.entrySet().stream()
                    .filter(x -> x.getKey() >= previousDocumentsCache.get(document).getLeft())
                    .flatMap(x -> x.getValue().stream())
                    .filter(x -> ! this.deletedQueriesIds.contains(x))
                    .collect(Collectors.toSet());

            Map<Integer, Boolean> tmp = this.resultCollector.getQueryMatchingResults();
            this.resultCollector.setQueryMatchingResults(notYetCheckedQueriesIds);
            publishMessage(new CacheActivationMessage(Arrays.stream(previouslyMatchedQueries).boxed().collect(Collectors.toSet())));
//            assert this.unmatchedTopics.size() < this.activeTopics.size();
            publishUnseenDocument(document);
            this.resultCollector.setQueryMatchingResults(tmp);
            Optional<Result> updatedResult = this.resultCollector.getCopyOfResultByDocumentId(document.getDocumentId());
            if (updatedResult.isEmpty()) throw new RuntimeException("Optimization doesn't work.");
            this.previousDocumentsCache.get(document).setLeft(this.currentTimestamp);
            this.previousDocumentsCache.get(document).setRight(updatedResult.get());
        } else {
            this.resultCollector.addResultFromCacheToQueue(document.getDocumentId(), previousDocumentsCache.get(document).getRight());
        }
    }

    private void publishUnseenDocument(Document document) {
        Set<String> uniqueWords = new HashSet<>(document.getWords().size());
        document.getWords().forEach(word -> {
            if (! uniqueWords.contains(word)) {
                publishMessage(new NextWordMessage(word));
                uniqueWords.add(word);
            }
        });
        publishMessage(new EODMessage());
    }

    private void publishMessage(Message message) {
        this.unmatchedTopics.forEach(topic -> topic.receive(message));
        this.unmatchedTopicIterator = this.unmatchedTopics.iterator();
        while (this.unmatchedTopicIterator.hasNext()) {
            this.unmatchedTopicIterator.next().processNextMessage();
        }
    }

}
