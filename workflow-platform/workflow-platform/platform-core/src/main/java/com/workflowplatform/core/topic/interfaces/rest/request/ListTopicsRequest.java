package com.workflowplatform.core.topic.interfaces.rest.request;

public record ListTopicsRequest(int page, int pageSize, String keyword, String status, String sortBy, String sortDir) {
}
