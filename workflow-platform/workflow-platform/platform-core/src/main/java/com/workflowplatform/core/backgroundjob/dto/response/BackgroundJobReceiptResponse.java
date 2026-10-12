package com.workflowplatform.core.backgroundjob.dto.response;

import java.util.UUID;

public record BackgroundJobReceiptResponse(UUID jobId, String status) {}
