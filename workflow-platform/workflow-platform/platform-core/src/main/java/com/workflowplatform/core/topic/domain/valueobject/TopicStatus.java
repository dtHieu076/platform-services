package com.workflowplatform.core.topic.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record TopicStatus(String value) {
    private static final Set<String> ALLOWED = Set.of("active", "inactive", "disabled", "archived");
    public TopicStatus {
        if (value == null || value.isBlank()) {
            value = "active";
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(value)) {
            throw new IllegalArgumentException("TOPIC_STATUS_UNKNOWN");
        }
    }
    public static TopicStatus of(String value) { return new TopicStatus(value); }
}
