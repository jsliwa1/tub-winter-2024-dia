package de.tub.dia.pubsub;

import de.tub.dia.enums.MatchType;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.commons.text.similarity.HammingDistance;
import org.apache.commons.text.similarity.LevenshteinDistance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiPredicate;

public class StateManager {

    private final DocumentPublisher publisher;
    private final ResultCollector resultCollector;

    private final List<Topic> addedTopics = new ArrayList<>();
    private final List<Topic> deletedTopics = new ArrayList<>();

    private final HashMap<Integer, QuerySubscriber> activeQueriesMap = new HashMap<>();
    private final HashMap<Triple<String, MatchType, Integer>, Topic> activeTopicsMap = new HashMap<>();

    private boolean wasLastOperationQueryAddOrDeleteFlag = false;

    public StateManager(DocumentPublisher publisher, ResultCollector resultCollector) {
        this.publisher = publisher;
        this.resultCollector = resultCollector;
    }

    public void addQuery(int queryId, String queryStr, MatchType type, int matchDistance) {
        QuerySubscriber subscriber = new QuerySubscriber(queryId, queryStr, type, matchDistance, this.resultCollector);
        this.activeQueriesMap.put(subscriber.getId(), subscriber);
        this.publisher.addQuery(queryId);
        this.resultCollector.addQuery(subscriber.getId());

        for (String keyword : subscriber.getSearchKeys()) {
            Triple<String, MatchType, Integer> triple = Triple.of(keyword, subscriber.getType(), subscriber.getMatchDistance());
            Topic topic = activeTopicsMap.get(triple);
            if (topic != null) {
                topic.addSubscription(subscriber);
            } else {
                Topic missingTopic = createTopic(triple);
                this.activeTopicsMap.put(triple, missingTopic);
                missingTopic.addSubscription(subscriber);
                this.addedTopics.add(missingTopic);
            }
        }
        this.wasLastOperationQueryAddOrDeleteFlag = true;
    }

    public void removeQuery(int queryId) {
        QuerySubscriber subscriber = this.activeQueriesMap.get(queryId);
        this.activeQueriesMap.remove(queryId);
        this.publisher.markQueryAsDeleted(queryId);
        this.resultCollector.removeQuery(queryId);
        for (String keyword : subscriber.getSearchKeys()) {
            Triple<String, MatchType, Integer> triple = Triple.of(keyword, subscriber.getType(), subscriber.getMatchDistance());
            Topic followedTopic = this.activeTopicsMap.get(triple);
            followedTopic.removeSubscription(queryId);
            if (followedTopic.assertNoSubscriptionsLeft()) {
                this.deletedTopics.add(followedTopic);
                this.activeTopicsMap.remove(triple);
            }
        }
        this.wasLastOperationQueryAddOrDeleteFlag = true;
    }

    public void updateStateBeforeNextDocument(int documentId) {
        if (this.wasLastOperationQueryAddOrDeleteFlag) {
            this.wasLastOperationQueryAddOrDeleteFlag = false;
            this.publisher.incrementTimestamp();
        }
        this.publisher.updateStateBeforeNextDocument(this.addedTopics, this.deletedTopics);
        this.resultCollector.updateStateBeforeNextDocument(documentId);
    }

    private Topic createTopic(Triple<String, MatchType, Integer> triple) {
        return new Topic(triple.getLeft(), this.publisher, getBiPredicate(triple));
    }

    private BiPredicate<String, String> getBiPredicate(Triple<String, MatchType, Integer> triple) {
        BiPredicate<String, String> predicate = null;
        switch (triple.getMiddle()) {
            case MT_EXACT_MATCH -> predicate = String::equals;
            case MT_EDIT_DIST -> {
                LevenshteinDistance levDist = new LevenshteinDistance(triple.getRight());
                predicate = (a, b) -> {
                    int dist = levDist.apply(a, b);
                    return dist != -1 && dist <= triple.getRight();
                };
            }
            case MT_HAMMING_DIST -> {
                HammingDistance hammingDist = new HammingDistance();
                predicate = (a, b) -> a.length() == b.length() &&
                        hammingDist.apply(a, b) <= triple.getRight();
            }
        }
        return predicate;
    }


}
