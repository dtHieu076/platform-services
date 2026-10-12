package com.workflowplatform.core.processinstance.dto.response;

import java.util.UUID;

public record BulkTerminateResultResponse(
    String mode, Integer matchedCount, Integer affectedCount, UUID backgroundJobId) {}
