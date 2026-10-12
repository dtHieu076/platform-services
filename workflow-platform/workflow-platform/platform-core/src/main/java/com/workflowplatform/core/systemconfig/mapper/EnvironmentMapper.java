package com.workflowplatform.core.systemconfig.mapper;

import com.workflowplatform.core.systemconfig.dto.response.EnvironmentResponse;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;

public final class EnvironmentMapper {

  private EnvironmentMapper() {}

  public static EnvironmentResponse toResponse(EnvironmentEntity entity) {
    if (entity == null) {
      return null;
    }
    return new EnvironmentResponse(
        entity.getId(),
        entity.getName(),
        entity.getDisplayName(),
        entity.getDescription(),
        entity.isProduction(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
