package com.reportplatform.core.consumer.domain.exception;

import com.reportplatform.core.consumer.domain.model.ConsumerCode;
import com.reportplatform.core.consumer.domain.model.ConsumerId;
import com.reportplatform.core.shared.domain.exception.NotFoundException;
import com.reportplatform.core.shared.domain.vo.TenantId;

public class ConsumerNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "CONSUMER_NOT_FOUND";
    public ConsumerNotFoundException(ConsumerId id) { super("Consumer not found: " + id); }
    public ConsumerNotFoundException(TenantId t, ConsumerCode c) {
        super("Consumer not found for tenant " + t + " code " + c);
    }
    @Override public String errorCode() { return CODE; }
}
