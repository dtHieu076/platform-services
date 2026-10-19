package com.workflowplatform.core.job.service;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.dto.response.JobDetailResponse;
import com.workflowplatform.core.job.dto.response.JobLookupResponse;
import com.workflowplatform.core.job.dto.response.JobPageResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface JobQueryService {

  JobPageResponse list(UUID environmentId, ListJobsRequest request, ActorPrincipal actor);

  JobDetailResponse getByZeebeKey(UUID environmentId, Long zeebeKey, ActorPrincipal actor);

  List<JobLookupResponse> lookupByZeebeKeys(
      UUID environmentId, Collection<Long> zeebeKeys, ActorPrincipal actor);
}
