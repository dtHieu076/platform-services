package com.workflowplatform.core.incident.domain.valueobject;

import java.util.Objects;

public record ZeebeJobKey(Long value) {
    public ZeebeJobKey { Objects.requireNonNull(value, "ZeebeJobKey"); if (value <= 0) throw new IllegalArgumentException("ZeebeJobKey must be positive"); }
    public static ZeebeJobKey of(Long value) { return new ZeebeJobKey(value); }
}
