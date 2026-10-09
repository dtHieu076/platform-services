package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.JobLookupPort;
import com.workflowplatform.core.incident.application.view.RelatedJobView;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JobLookupAdapter implements JobLookupPort {
  public RelatedJobView relatedJob(UUID jobId) {
    return null;
  }
}
