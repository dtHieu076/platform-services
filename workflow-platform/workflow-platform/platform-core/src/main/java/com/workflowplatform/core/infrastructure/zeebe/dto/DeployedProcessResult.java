package com.workflowplatform.core.infrastructure.zeebe.dto;

/** One process deployed as part of a DeployResourceCommand response. */
public record DeployedProcessResult(String bpmnProcessId, int version, long processDefinitionKey) {}
