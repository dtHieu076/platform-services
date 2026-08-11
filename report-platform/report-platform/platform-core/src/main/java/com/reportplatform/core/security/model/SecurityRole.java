package com.reportplatform.core.security.model;

/**
 * Vai trò dùng ở tầng security (khớp tên với admin.domain.model.AdminRole để
 * JWT claim "role" resolve được qua valueOf. OPERATOR là tenant-scoped admin/operator; không dùng TENANT_ADMIN riêng).
 */
public enum SecurityRole {
    SUPER_ADMIN,
    OPERATOR,
    AUDITOR,
    CONSUMER,
    PROVIDER
}
