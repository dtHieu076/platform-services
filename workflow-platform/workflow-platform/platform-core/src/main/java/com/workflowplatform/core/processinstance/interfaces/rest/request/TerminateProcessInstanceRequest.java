package com.workflowplatform.core.processinstance.interfaces.rest.request;

public record TerminateProcessInstanceRequest(String reason, Boolean notifyActiveWorkers, Boolean confirm) {}
