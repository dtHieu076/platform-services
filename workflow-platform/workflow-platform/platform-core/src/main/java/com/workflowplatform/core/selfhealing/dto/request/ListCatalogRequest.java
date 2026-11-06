package com.workflowplatform.core.selfhealing.dto.request;

import java.util.UUID;

public record ListCatalogRequest(
    Integer page,
    Integer pageSize,
    String source,
    String suggestionStatus,
    Boolean enabled,
    UUID processDefinitionId,
    String jobType,
    String search) {

  public int safePage() {
    return page == null || page < 1 ? 1 : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? 20 : Math.min(pageSize, 100);
  }
}
