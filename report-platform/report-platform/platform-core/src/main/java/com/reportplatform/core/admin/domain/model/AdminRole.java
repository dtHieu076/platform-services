package com.reportplatform.core.admin.domain.model;

/**
 * Vai trò của admin user. Ảnh hưởng quyền truy cập vào các endpoint.
 */
public enum AdminRole {
    SUPER_ADMIN,   // toàn quyền
    OPERATOR,      // tenant-scoped admin/operator: vận hành tenant được gán, provider, consumer, job
    AUDITOR        // chỉ đọc: dashboard, audit log
}
