package com.workflowplatform.core.infrastructure.zeebe.dto;

import java.util.List;

/** Result of a Zeebe DeployResourceCommand. */
public record DeployResult(long deploymentKey, List<DeployedProcessResult> processes) {}
