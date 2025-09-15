package de.tub.dia.pubsub.messages;

public class QueryResultCollectorMessage implements Message {

    public final int queryId;
    public final boolean isMatched;

    public QueryResultCollectorMessage(int queryId, boolean isMatched) {
        this.queryId = queryId;
        this.isMatched = isMatched;
    }

}
