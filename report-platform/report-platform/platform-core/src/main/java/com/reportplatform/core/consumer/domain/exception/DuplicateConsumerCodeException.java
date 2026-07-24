package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class DuplicateConsumerCodeException extends RuntimeException implements ConflictException {
    private static final String CODE = "CONSUMER_CODE_DUPLICATED";
    public DuplicateConsumerCodeException(TenantId t, ConsumerCode c) {
        super("Consumer code already exists for tenant " + t + ": " + c);
    }
    @Override public String errorCode() { return CODE; }
}
