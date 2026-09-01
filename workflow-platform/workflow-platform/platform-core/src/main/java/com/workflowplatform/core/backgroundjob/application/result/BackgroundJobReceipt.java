package com.workflowplatform.core.backgroundjob.application.result;

import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import java.util.UUID;

public record BackgroundJobReceipt(
    UUID jobId, 
    BackgroundJobStatus status
) {}
