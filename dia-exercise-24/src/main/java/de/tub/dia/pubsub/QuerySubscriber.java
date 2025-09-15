package de.tub.dia.pubsub;

import de.tub.dia.enums.MatchType;
import de.tub.dia.model.Query;
import de.tub.dia.pubsub.messages.EODMessage;
import de.tub.dia.pubsub.messages.MatchFoundInTopicMessage;
import de.tub.dia.pubsub.messages.Message;
import de.tub.dia.pubsub.messages.QueryResultCollectorMessage;

public class QuerySubscriber extends Query {

    private int unmatchedKeywordsCounter;
    private int messagesToBeReceivedCounter;
    private boolean EODMessageAlreadySent;
    private final ResultCollector resultCollector;

    public QuerySubscriber(int queryId, String queryStr, MatchType type, int matchDistance, ResultCollector resultCollector) {
        super(queryId, queryStr, type, matchDistance);
        this.unmatchedKeywordsCounter = this.getSearchKeys().size();
        this.messagesToBeReceivedCounter = this.getSearchKeys().size();
        this.EODMessageAlreadySent = false;
        this.resultCollector = resultCollector;
    }

    private void updateStateBeforeNextDocument() {
        this.EODMessageAlreadySent = false;
        this.unmatchedKeywordsCounter = this.getSearchKeys().size();
        this.messagesToBeReceivedCounter = this.getSearchKeys().size();
    }

    public void notifyQuery(Message message) {
        if (message instanceof MatchFoundInTopicMessage) {
            if (--unmatchedKeywordsCounter == 0) {
                this.resultCollector.notifyResultCollector(new QueryResultCollectorMessage(this.getId(), true));
            }
        } else if (message instanceof EODMessage) {
            if (! this.EODMessageAlreadySent) {
                this.EODMessageAlreadySent = true;
                this.resultCollector.notifyResultCollector(new QueryResultCollectorMessage(this.getId(), false));
            }
        } else {
            throw new RuntimeException("QuerySubscriber " + this.getId() + " received a message of unsupported type.");
        }
        if (--this.messagesToBeReceivedCounter == 0) updateStateBeforeNextDocument();
    }
}
