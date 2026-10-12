package com.workflowplatform.core.auditlog.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.dto.response.AuditLogDetailResponse;
import com.workflowplatform.core.auditlog.dto.response.AuditLogResponse;
import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import java.util.Map;

public final class AuditLogMapper {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private AuditLogMapper() {}

  public static AuditLogResponse toListItem(AuditLogDetailResponse detail) {
    if (detail == null) {
      return null;
    }
    return new AuditLogResponse(
        detail.id(),
        detail.actorType(),
        detail.actorUserId(),
        detail.actorServiceId(),
        detail.actorName(),
        detail.action(),
        detail.resourceType(),
        detail.resourceId(),
        detail.resourceName(),
        detail.ipAddress(),
        detail.createdAt());
  }

  public static AuditLogDetailResponse toDetail(AuditLogEntity entity) {
    if (entity == null) {
      return null;
    }
    return new AuditLogDetailResponse(
        entity.getId(),
        entity.getEnvironmentId(),
        entity.getActorType(),
        entity.getActorUserId(),
        entity.getActorServiceId(),
        null, // actorName — code cũ luôn null (không resolve)
        entity.getAction(),
        entity.getResourceType(),
        entity.getResourceId(),
        entity.getResourceName(),
        parseJsonToMap(entity.getBeforeState()),
        parseJsonToMap(entity.getAfterState()),
        entity.getReason(),
        entity.getIpAddress(),
        entity.getUserAgent(),
        entity.getRequestId(),
        entity.getCreatedAt());
  }

  private static Map<String, Object> parseJsonToMap(String json) {
    if (json == null || json.isBlank()) {
      return null;
    }
    try {
      return OBJECT_MAPPER.readValue(json.trim(), MAP_TYPE);
    } catch (Exception e) {
      return Map.of("raw", json);
    }
  }
}
