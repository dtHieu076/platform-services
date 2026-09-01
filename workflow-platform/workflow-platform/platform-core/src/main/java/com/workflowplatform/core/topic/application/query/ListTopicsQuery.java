package com.workflowplatform.core.topic.application.query;

public record ListTopicsQuery(String environment, int page, int pageSize, String keyword, String status, String sortBy, String sortDir) {
}
