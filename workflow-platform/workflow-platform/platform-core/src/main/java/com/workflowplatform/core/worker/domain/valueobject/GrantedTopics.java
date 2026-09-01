package com.workflowplatform.core.worker.domain.valueobject;

import java.util.List;

public record GrantedTopics(List<String> values) {
    public GrantedTopics {
        values = values == null ? List.of() : values.stream()
            .filter(value -> value != null && !value.isBlank())
            .map(String::trim)
            .distinct()
            .toList();
    }
    public static GrantedTopics of(List<String> values) { return new GrantedTopics(values); }
    public boolean contains(String topic) {
        if (topic == null || topic.isBlank()) {
            return true;
        }
        String normalized = topic.trim();
        return values.stream().anyMatch(value -> value.equalsIgnoreCase(normalized));
    }
}
