package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.port.out.ProviderLookupPort;
import com.reportplatform.core.reportdefinition.domain.exception.ProviderNotValidException;

import java.util.UUID;

/** US-011 S3: kiểm Provider tồn tại + cùng tenant (providerId nullable -> bỏ qua). */
final class ProviderValidation {
    private ProviderValidation() {}

    static void validate(ProviderLookupPort port, UUID providerId, UUID tenantId) {
        if (providerId == null) return;   // S4: không gán provider là hợp lệ
        ProviderLookupPort.ProviderInfo info = port.lookup(providerId)
                .orElseThrow(() -> new ProviderNotValidException(providerId, "không tồn tại"));
        if (!info.tenantId().equals(tenantId)) {
            throw new ProviderNotValidException(providerId, "không thuộc tenant này");
        }
    }
}
