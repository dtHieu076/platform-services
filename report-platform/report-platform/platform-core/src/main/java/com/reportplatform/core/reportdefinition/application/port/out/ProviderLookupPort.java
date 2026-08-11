package com.reportplatform.core.reportdefinition.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * US-011 S3: reportdefinition cần kiểm Provider tồn tại + cùng tenant khi gán vào Definition.
 * §8.1 — port do reportdefinition khai báo; adapter (infrastructure) gọi provider.GetProviderUseCase.
 * Trả tenantId để use case so khớp; active để tham khảo (không bắt buộc ACTIVE khi cấu hình).
 */
public interface ProviderLookupPort {
    Optional<ProviderInfo> lookup(UUID providerId);
    record ProviderInfo(UUID providerId, UUID tenantId, boolean active) {}
}
