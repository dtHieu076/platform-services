package com.reportplatform.core.admin.application.port.out;

import java.util.UUID;

/**
 * Cấp id của Admin đang thực hiện request (từ SecurityContext) — dùng cho guard
 * "không tự disable". Giữ use case thuần: không import Spring Security.
 */
public interface CurrentAdminProvider {
    UUID currentAdminId();
}
