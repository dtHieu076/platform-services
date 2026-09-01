package com.workflowplatform.core.auditlog.interfaces.rest.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;
import com.workflowplatform.core.auditlog.application.result.AuditLogView;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ExportAuditLogsRequest;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ListAuditLogsRequest;
import com.workflowplatform.core.auditlog.interfaces.rest.response.AuditLogDetailResponse;
import com.workflowplatform.core.auditlog.interfaces.rest.response.AuditLogPageResponse;
import com.workflowplatform.core.auditlog.interfaces.rest.response.AuditLogResponse;
import java.util.Map;
import java.util.UUID;

public final class AuditLogRestMapper {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private final ObjectMapper objectMapper;

    public AuditLogRestMapper() {
        this(new ObjectMapper());
    }

    public AuditLogRestMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public ListAuditLogsQuery toQuery(UUID environmentId, ListAuditLogsRequest request) {
        return new ListAuditLogsQuery(
                environmentId,
                request.page(),
                request.pageSize(),
                request.actorUserId(),
                request.action(),
                request.resourceType(),
                request.createdAfter(),
                request.createdBefore());
    }

    public ExportAuditLogsQuery toQuery(UUID environmentId, ExportAuditLogsRequest request) {
        return new ExportAuditLogsQuery(
                environmentId,
                request.actorUserId(),
                request.action(),
                request.resourceType(),
                request.createdAfter(),
                request.createdBefore(),
                100000);
    }

    public AuditLogPageResponse toResponse(AuditLogPageView view) {
        return new AuditLogPageResponse(
                view.items().stream().map(this::toResponse).toList(),
                view.totalItems(),
                view.page(),
                view.pageSize());
    }

    public AuditLogResponse toResponse(AuditLogView v) {
        return new AuditLogResponse(
                v.id(),
                v.actorType(),
                v.actorUserId(),
                v.actorServiceId(),
                v.actorName(),
                v.action(),
                v.resourceType(),
                v.resourceId(),
                v.resourceName(),
                v.ipAddress(),
                v.createdAt());
    }

    public AuditLogDetailResponse toResponse(AuditLogDetailView v) {
        return new AuditLogDetailResponse(
                v.id(),
                v.environmentId(),
                v.actorType(),
                v.actorUserId(),
                v.actorServiceId(),
                v.actorName(),
                v.action(),
                v.resourceType(),
                v.resourceId(),
                v.resourceName(),
                parseJsonToMap(v.beforeState()),
                parseJsonToMap(v.afterState()),
                v.reason(),
                v.ipAddress(),
                v.userAgent(),
                v.requestId(),
                v.createdAt());
    }

    private Map<String, Object> parseJsonToMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json.trim(), MAP_TYPE);
        } catch (Exception e) {
            return Map.of("raw", json);
        }
    }
}