package de.tub.dia.pubsub;

import de.tub.dia.pubsub.messages.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;

public class Topic {

    private final String searchKey;
    private final BiPredicate<String, String> predicate;

    private final DocumentPublisher publisher;
    private final Map<Integer, QuerySubscriber> subscribingQueriesMap = new HashMap<>();
    private Message nextIncomingMessage = null;

    public Topic(String searchKey, DocumentPublisher publisher, BiPredicate<String, String> predicate) {
        this.searchKey = searchKey;
        this.publisher = publisher;
        this.predicate = predicate;
    }

    public void addSubscription(QuerySubscriber subscriber) {
        subscribingQueriesMap.put(subscriber.getId(), subscriber);
    }

    public void removeSubscription(int queryId) {
        subscribingQueriesMap.remove(queryId);
    }

    public boolean assertNoSubscriptionsLeft() {
        return this.subscribingQueriesMap.isEmpty();
    }

    public void receive(Message message) {
        if (this.nextIncomingMessage == null) {
            this.nextIncomingMessage = message;
        } else {
            throw new RuntimeException("Trying to add a new message to a topic, when an old one is still there.");
        }
    }

    public void processNextMessage() {
        if (this.nextIncomingMessage != null) {
            Message message = this.nextIncomingMessage;
            this.nextIncomingMessage = null;
            if (message instanceof NextWordMessage) {
                if (predicate.test(this.searchKey, ((NextWordMessage) message).word)) {
                    notifyPublisherOnMatch();
                    notifySubscribingQueries(new MatchFoundInTopicMessage());
                }
            } else if (message instanceof EODMessage) {
                notifySubscribingQueries(message);
            } else if (message instanceof CacheActivationMessage) {
                boolean noNeedToProcessFlag = this.subscribingQueriesMap.keySet().stream()
                        .anyMatch(x -> ((CacheActivationMessage) message).matchedQueriesIds.contains(x));
                if (noNeedToProcessFlag) {
                    notifyPublisherOnMatch();
                    notifySubscribingQueries(new MatchFoundInTopicMessage());
                }
            } else {
                throw new RuntimeException("Topic received an unsupported type of message.");
            }
        } else {
            throw new RuntimeException("Trying to process a message, but it's not there.");
        }
    }

    private void notifyPublisherOnMatch() {
        this.publisher.notifyPublisherTopicIsDone();
    }

    private void notifySubscribingQueries(Message message) {
        this.subscribingQueriesMap.forEach((id, query) -> query.notifyQuery(message));
    }

}
