package de.tub.dia;

import de.tub.dia.enums.ErrorCode;
import de.tub.dia.enums.MatchType;
import de.tub.dia.model.Result;

public interface SolutionAPI {

    ErrorCode startQuery(int queryId, String queryStr, MatchType type, int matchDistance);
    ErrorCode endQuery(int queryId);
    ErrorCode matchDocument(int documentId, String content);
    ErrorCode getNextAvailResult(Result result);

}
