package de.tub.dia.pubsub.messages;

import java.util.Set;

public class CacheActivationMessage implements Message {

    public final Set<Integer> matchedQueriesIds;

    public CacheActivationMessage(Set<Integer> matchedQueriesIds) {
        this.matchedQueriesIds = matchedQueriesIds;
    }
}
