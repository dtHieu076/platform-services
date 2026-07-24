package com.reportplatform.core.incomingdata.domain.exception;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataStatus;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class InvalidIncomingDataStatusTransitionException extends RuntimeException implements ConflictException {
    private static final String CODE = "INCOMING_DATA_STATUS_TRANSITION_INVALID";
    public InvalidIncomingDataStatusTransitionException(IncomingDataId id,
                                                        IncomingDataStatus from, IncomingDataStatus to) {
        super("Invalid IncomingData status transition for " + id + ": " + from + " -> " + to);
    }
    @Override public String errorCode() { return CODE; }
}
