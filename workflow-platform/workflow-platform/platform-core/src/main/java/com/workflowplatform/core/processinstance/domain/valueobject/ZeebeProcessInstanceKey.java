package com.workflowplatform.core.processinstance.domain.valueobject;

import java.util.Objects;

public record ZeebeProcessInstanceKey(Long value) {
    public ZeebeProcessInstanceKey { Objects.requireNonNull(value, "ZeebeProcessInstanceKey"); if (value <= 0) throw new IllegalArgumentException("ZeebeProcessInstanceKey must be positive"); }
    public static ZeebeProcessInstanceKey of(Long value) { return new ZeebeProcessInstanceKey(value); }
}
