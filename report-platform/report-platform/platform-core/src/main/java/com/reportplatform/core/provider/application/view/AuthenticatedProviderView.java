package com.reportplatform.core.provider.application.view;

import java.util.UUID;

/**
 * Kết quả xác thực API key: đủ dùng cho SecurityFilter set context.
 */
public record AuthenticatedProviderView(UUID providerId, UUID tenantId, String providerCode) {}
