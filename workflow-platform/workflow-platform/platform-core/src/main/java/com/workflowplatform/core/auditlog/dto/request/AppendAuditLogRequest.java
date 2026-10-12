package com.workflowplatform.core.auditlog.dto.request;

import java.util.Map;
import java.util.UUID;

/**
 * Request ghi log kiểm toán. Cross-module contract — được gọi từ ~10 module khác.
 *
 * <p>Giữ các static factory method để call site chỉ cần đổi import + tên class.
 */
public record AppendAuditLogRequest(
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

  /** Environment-scoped, actor resolve từ AuditLogWriter. */
  public static AppendAuditLogRequest forCurrentActorAction(
      UUID environmentId,
      String action,
      String resourceType,
      String resourceId,
      String resourceName,
      Map<String, Object> beforeState,
      Map<String, Object> afterState,
      String reason) {

    return new AppendAuditLogRequest(
        environmentId,
        null,
        null,
        null,
        action,
        resourceType,
        resourceId,
        resourceName,
        beforeState,
        afterState,
        reason,
        null,
        null,
        null);
  }

  /** Environment-scoped với user actor known. */
  public static AppendAuditLogRequest forUserAction(
      UUID environmentId,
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

    return new AppendAuditLogRequest(
        environmentId,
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

  /** Non-environment-scoped với user actor known. */
  public static AppendAuditLogRequest forUserAction(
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

    return new AppendAuditLogRequest(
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

  /** User action không có before/after. */
  public static AppendAuditLogRequest forUserSimple(
      UUID actorUserId,
      String action,
      String resourceType,
      String resourceId,
      String resourceName,
      String reason,
      String ipAddress,
      String userAgent) {

    return forUserAction(
        actorUserId,
        action,
        resourceType,
        resourceId,
        resourceName,
        null,
        null,
        reason,
        ipAddress,
        userAgent);
  }

  /** System action (background worker, cron). */
  public static AppendAuditLogRequest forSystemAction(
      String action,
      String resourceType,
      String resourceId,
      String resourceName,
      Map<String, Object> afterState,
      String reason,
      String ipAddress,
      String userAgent) {

    return new AppendAuditLogRequest(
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

  /** Service action (từ service actor). */
  public static AppendAuditLogRequest forServiceAction(
      UUID actorServiceId,
      String action,
      String resourceType,
      String resourceId,
      String resourceName,
      String reason) {

    return new AppendAuditLogRequest(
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
