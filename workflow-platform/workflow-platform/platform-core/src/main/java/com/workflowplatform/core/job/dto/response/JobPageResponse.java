package com.workflowplatform.core.job.dto.response;

import java.util.List;

public record JobPageResponse(
    List<JobListItemResponse> items, long totalItems, int page, int pageSize) {

  public JobPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
