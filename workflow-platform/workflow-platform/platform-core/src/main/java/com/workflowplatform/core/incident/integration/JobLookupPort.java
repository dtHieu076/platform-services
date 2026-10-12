package com.workflowplatform.core.incident.integration;

import com.workflowplatform.core.incident.dto.response.RelatedJobResponse;
import java.util.UUID;

public interface JobLookupPort {
  RelatedJobResponse relatedJob(UUID jobId);
}
