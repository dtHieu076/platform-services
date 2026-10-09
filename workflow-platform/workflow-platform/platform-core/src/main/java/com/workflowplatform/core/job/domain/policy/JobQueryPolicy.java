package com.workflowplatform.core.job.domain.policy;

import com.workflowplatform.core.job.domain.valueobject.JobStatus;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public final class JobQueryPolicy {
  private static final int MAX_PAGE_SIZE = 100;
  private static final Set<String> ALLOWED_SORTS =
      Set.of("createdAt", "completedAt", "lockExpiryTime", "status", "topicName");
  private static final Set<String> ALLOWED_SORT_DIRECTIONS = Set.of("asc", "desc");

  public void validate(
      int page, int pageSize, String sortBy, String sortDir, List<String> statuses) {
    if (page < 1) {
      throw new IllegalArgumentException("JOB_PAGE_MUST_START_AT_ONE");
    }
    if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
      throw new IllegalArgumentException("JOB_PAGE_SIZE_OUT_OF_RANGE");
    }
    if (sortBy != null && !sortBy.isBlank() && !ALLOWED_SORTS.contains(sortBy)) {
      throw new IllegalArgumentException("JOB_SORT_FIELD_NOT_ALLOWED");
    }
    if (sortDir != null
        && !sortDir.isBlank()
        && !ALLOWED_SORT_DIRECTIONS.contains(sortDir.toLowerCase())) {
      throw new IllegalArgumentException("JOB_SORT_DIRECTION_NOT_ALLOWED");
    }
    if (statuses != null) {
      statuses.forEach(JobStatus::of);
    }
  }
}
