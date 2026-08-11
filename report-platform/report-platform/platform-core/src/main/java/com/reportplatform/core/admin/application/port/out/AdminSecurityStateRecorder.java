package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.domain.model.Admin;

/**
 * Ghi nhận trạng thái bảo mật của Admin (failedAttempts / lockedUntil / status)
 * như một SỰ THẬT BỀN VỮNG — phải commit kể cả khi request đăng nhập thất bại và
 * ném exception (G3). Adapter cài @Transactional(REQUIRES_NEW) + publish event.
 */
public interface AdminSecurityStateRecorder {
    void record(Admin admin);
}