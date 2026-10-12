package com.workflowplatform.core.processinstance.dto.request;

public record TerminateProcessInstanceRequest(
    String reason, Boolean notifyActiveWorkers, Boolean confirm) {}
