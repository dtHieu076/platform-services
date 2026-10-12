package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.dto.response.RelatedJobResponse;
import com.workflowplatform.core.incident.integration.JobLookupPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JobLookupAdapter implements JobLookupPort {

  @Override
  public RelatedJobResponse relatedJob(UUID jobId) {
    // Code cũ giữ nguyên — trả null
    return null;
  }
}
