package com.workflowplatform.core.backgroundjob.application.result;

public record BackgroundJobLogView(String fileName, byte[] content, String contentType) {}
