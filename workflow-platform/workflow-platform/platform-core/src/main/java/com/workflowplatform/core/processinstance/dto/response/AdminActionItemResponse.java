package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;

public record AdminActionItemResponse(
    String action, String description, String performedBy, Instant performedAt, String reason) {}
