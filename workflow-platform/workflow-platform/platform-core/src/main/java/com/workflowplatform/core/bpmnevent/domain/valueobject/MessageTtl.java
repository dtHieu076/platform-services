package com.workflowplatform.core.bpmnevent.domain.valueobject;

import java.time.Duration;

public record MessageTtl(Duration value) {
    public MessageTtl {
        if (value != null && value.isNegative()) {
            throw new IllegalArgumentException("message ttl must not be negative");
        }
    }

    public static MessageTtl of(Duration value) {
        return new MessageTtl(value);
    }
}
