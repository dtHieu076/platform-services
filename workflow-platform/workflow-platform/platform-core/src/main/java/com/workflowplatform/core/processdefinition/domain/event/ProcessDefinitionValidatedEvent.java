package com.workflowplatform.core.processdefinition.domain.event;

public record ProcessDefinitionValidatedEvent(String bpmnProcessId, boolean valid, java.time.Instant occurredAt) {}
