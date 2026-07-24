package com.reportplatform.core.incomingdata.domain.exception;

import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class IncomingDataNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "INCOMING_DATA_NOT_FOUND";
    public IncomingDataNotFoundException(IncomingDataId id) { super("IncomingData not found: " + id); }
    public IncomingDataNotFoundException(TenantId t, CorrelationId c) {
        super("IncomingData not found for tenant " + t + " correlationId " + c);
    }
    @Override public String errorCode() { return CODE; }
}
