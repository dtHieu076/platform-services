package com.workflowplatform.core.backgroundjob.dto.response;

public record BackgroundJobLogResponse(String fileName, byte[] content, String contentType) {}
