package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.time.Instant;

public record AdminActionItemResponse(
    String action, String description, String performedBy, Instant performedAt, String reason) {}
