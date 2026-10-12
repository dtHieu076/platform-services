package com.workflowplatform.core.processinstance.dto.response;

import java.time.Instant;

public record MoveTokenResponse(
    Long fromElementInstanceKey, String fromElementId, String toElementId, Instant movedAt) {}
