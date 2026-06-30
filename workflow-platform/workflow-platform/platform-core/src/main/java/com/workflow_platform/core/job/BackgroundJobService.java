package com.workflow_platform.core.job;

import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import java.util.UUID;

public interface BackgroundJobService {
    BackgroundJobResponse getJobStatus(UUID id);
}