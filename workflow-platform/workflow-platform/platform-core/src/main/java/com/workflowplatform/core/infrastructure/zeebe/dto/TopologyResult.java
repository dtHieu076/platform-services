package com.workflowplatform.core.infrastructure.zeebe.dto;

/** Result of a Zeebe TopologyCommand, used for connection testing (UC-41) and health checks. */
public record TopologyResult(boolean success, long latencyMs, String error) {}
