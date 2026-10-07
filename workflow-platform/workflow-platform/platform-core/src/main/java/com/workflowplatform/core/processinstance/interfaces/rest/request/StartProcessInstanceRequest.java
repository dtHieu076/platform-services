package com.workflowplatform.core.processinstance.interfaces.rest.request;

public record StartProcessInstanceRequest(
    String processKey,
    java.util.Map<String, Object> variables,
    String businessKey,
    String callerReference) {}
