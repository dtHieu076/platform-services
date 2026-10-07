package com.workflowplatform.core.processinstance.application.view;

import java.time.Instant;

public record AdminActionItemView(
    String action, String description, String performedBy, Instant performedAt, String reason) {}
