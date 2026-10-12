package com.workflowplatform.core.integration.dto.request;

import java.util.UUID;

public record ListServicesRequest(
    Integer page,
    Integer pageSize,
    String search,
    String status,
    UUID ownerTeamId,
    String connectionStatus) {

  public int safePage() {
    return page == null || page < 1 ? 1 : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
  }
}
