package de.tub.dia.solution;

import de.tub.dia.SolutionAPI;
import de.tub.dia.enums.ErrorCode;
import de.tub.dia.enums.MatchType;
import de.tub.dia.model.Document;
import de.tub.dia.model.Result;
import de.tub.dia.pubsub.DocumentPublisher;
import de.tub.dia.pubsub.ResultCollector;
import de.tub.dia.pubsub.StateManager;

public class PubSubSolutionImpl implements SolutionAPI {

    private final DocumentPublisher publisher;
    private final ResultCollector resultCollector;
    private final StateManager manager;

    public PubSubSolutionImpl() {
        this.resultCollector = new ResultCollector();
        this.publisher = new DocumentPublisher(this.resultCollector);
        this.manager = new StateManager(this.publisher, this.resultCollector);
    }

    @Override
    public ErrorCode startQuery(int queryId, String queryStr, MatchType type, int matchDistance) {
        try {
            this.manager.addQuery(queryId, queryStr, type, matchDistance);
            return ErrorCode.EC_SUCCESS;
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode endQuery(int queryId) {
        try {
            this.manager.removeQuery(queryId);
            return ErrorCode.EC_SUCCESS;
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode matchDocument(int documentId, String content) {
        try {
            Document document = new Document(documentId, content);
            this.manager.updateStateBeforeNextDocument(documentId);
            this.publisher.publishDocument(document);
            return ErrorCode.EC_SUCCESS;
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }

    @Override
    public ErrorCode getNextAvailResult(Result result) {
        try {
            Result nextResult = this.resultCollector.getNextAvailableResult();
            if (nextResult == null) return ErrorCode.EC_NO_AVAIL_RES;
            result.setResultInfo(nextResult.getDocumentId(), nextResult.getMatchingQueriesIds());
            return ErrorCode.EC_SUCCESS;
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return ErrorCode.EC_FAIL;
        }
    }
}
