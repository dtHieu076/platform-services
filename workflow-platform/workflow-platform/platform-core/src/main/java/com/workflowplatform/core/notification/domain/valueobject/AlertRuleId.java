package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record AlertRuleId(UUID value) {
    public AlertRuleId {
        Objects.requireNonNull(value, "alertRuleId");
    }
    public static AlertRuleId of(UUID value) { return new AlertRuleId(value); }
}
