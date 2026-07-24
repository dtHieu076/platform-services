package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class ConsumerAlreadyInactiveException extends RuntimeException implements ConflictException {
    private static final String CODE = "CONSUMER_ALREADY_INACTIVE";
    public ConsumerAlreadyInactiveException(ConsumerId id) { super("Consumer already inactive: " + id); }
    @Override public String errorCode() { return CODE; }
}
