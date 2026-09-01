package com.workflowplatform.core.job.application.query;

import java.util.UUID;

public record GetJobByIdQuery(String environment, UUID jobId) {
}
