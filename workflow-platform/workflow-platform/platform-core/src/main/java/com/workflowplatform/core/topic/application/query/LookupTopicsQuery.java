package com.workflowplatform.core.topic.application.query;

public record LookupTopicsQuery(String environment, String keyword, int limit) {
}
