// platform-core/src/main/java/com/reportplatform/core/tenant/domain/exception/TenantConcurrentModificationException.java
package com.reportplatform.core.tenant.domain.exception;

import com.reportplatform.core.shared.domain.exception.ConflictException;
import com.reportplatform.core.shared.domain.vo.TenantId;

/**
 * Ném khi 2 thao tác đồng thời sửa cùng 1 tenant (optimistic lock, US-05).
 * implements ConflictException → GlobalExceptionHandler map HTTP 409.
 */
public class TenantConcurrentModificationException extends RuntimeException implements ConflictException {

    private static final String CODE = "TENANT_CONCURRENT_MODIFICATION";

    public TenantConcurrentModificationException(TenantId id) {
        super("Tenant đã bị sửa đồng thời bởi thao tác khác: " + id);
    }

    @Override
    public String errorCode() { return CODE; }
}