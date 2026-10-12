package com.workflowplatform.core.backgroundjob.dto.request;

import java.util.UUID;

public record UpdateBackgroundJobProgressRequest(UUID jobId, int processedCount, int totalCount) {}
