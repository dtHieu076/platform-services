package com.reportplatform.core.auditlog.domain.model;

/**
 * Loại chủ thể gây ra sự kiện audit.
 */
public enum ActorType {
    ADMIN,      // admin user thao tác qua admin API
    TENANT,     // tenant thao tác qua provider/consumer API bằng apiKey
    SYSTEM      // job hệ thống (scheduler, retry, cleanup)
}
