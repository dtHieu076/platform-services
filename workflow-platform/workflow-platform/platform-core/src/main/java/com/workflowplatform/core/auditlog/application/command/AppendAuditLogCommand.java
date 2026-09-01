package com.workflowplatform.core.auditlog.application.command;

import java.util.Map;
import java.util.UUID;

/**
 * Command vận chuyển dữ liệu ghi log kiểm toán.
 * Cung cấp các static factory methods trực quan cho từng loại chủ thể (User, Service, System).
 */
public record AppendAuditLogCommand(
        UUID environmentId,
        String actorType,
        UUID actorUserId,
        UUID actorServiceId,
        String action,
        String resourceType,
        String resourceId,
        String resourceName,
        Map<String, Object> beforeState,
        Map<String, Object> afterState,
        String reason,
        String ipAddress,
        String userAgent,
        String requestId) {

    public static AppendAuditLogCommand forUserAction(
            UUID actorUserId,
            String action,
            String resourceType,
            String resourceId,
            String resourceName,
            Map<String, Object> beforeState,
            Map<String, Object> afterState,
            String reason,
            String ipAddress,
            String userAgent) {
        return new AppendAuditLogCommand(
                null,
                "USER",
                actorUserId,
                null,
                action,
                resourceType,
                resourceId,
                resourceName,
                beforeState,
                afterState,
                reason,
                ipAddress,
                userAgent,
                null);
    }

    public static AppendAuditLogCommand forUserSimple(
            UUID actorUserId,
            String action,
            String resourceType,
            String resourceId,
            String resourceName,
            String reason,
            String ipAddress,
            String userAgent) {
        return forUserAction(actorUserId, action, resourceType, resourceId, resourceName, null, null, reason, ipAddress,
                userAgent);
    }

    public static AppendAuditLogCommand forSystemAction(
            String action,
            String resourceType,
            String resourceId,
            String resourceName,
            Map<String, Object> afterState,
            String reason,
            String ipAddress,
            String userAgent) {
        return new AppendAuditLogCommand(
                null,
                "SYSTEM",
                null,
                null,
                action,
                resourceType,
                resourceId,
                resourceName,
                null,
                afterState,
                reason,
                ipAddress,
                userAgent,
                null);
    }

    public static AppendAuditLogCommand forServiceAction(
            UUID actorServiceId,
            String action,
            String resourceType,
            String resourceId,
            String resourceName,
            String reason) {
        return new AppendAuditLogCommand(
                null,
                "SERVICE",
                null,
                actorServiceId,
                action,
                resourceType,
                resourceId,
                resourceName,
                null,
                null,
                reason,
                null,
                null,
                null);
    }
}