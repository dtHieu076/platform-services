package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;

public record VariableOverrideResponse(String variableName, Object newValue, Instant updatedAt) {}
