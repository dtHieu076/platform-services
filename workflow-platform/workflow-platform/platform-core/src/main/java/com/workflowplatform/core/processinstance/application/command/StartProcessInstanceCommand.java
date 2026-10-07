package com.workflowplatform.core.processinstance.application.command;

public record StartProcessInstanceCommand(
    java.util.UUID environmentId,
    String processKey,
    java.util.Map<String, Object> variables,
    String businessKey,
    String callerReference) {}
