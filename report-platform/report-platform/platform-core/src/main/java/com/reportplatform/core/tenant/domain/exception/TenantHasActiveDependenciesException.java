package com.reportplatform.core.tenant.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

/**
 * chặn archive khi tenant còn phụ thuộc ACTIVE.
 * implements ConflictException → GlobalExceptionHandler map HTTP 409.
 *
 * <p>Domain chỉ nhận String detail (primitive) — KHÔNG import application type,
 * giữ đúng chiều phụ thuộc (domain không biết application.port.out).
 */
public class TenantHasActiveDependenciesException extends RuntimeException implements ConflictException {

    private static final String CODE = "TENANT_HAS_ACTIVE_DEPENDENCIES";

    public TenantHasActiveDependenciesException(TenantId id, String dependencyDetail) {
        super("Không thể lưu trữ tenant " + id + " vì còn phụ thuộc: " + dependencyDetail
                + ". Dùng force-archive nếu muốn buộc lưu trữ.");
    }

    @Override
    public String errorCode() { return CODE; }
}