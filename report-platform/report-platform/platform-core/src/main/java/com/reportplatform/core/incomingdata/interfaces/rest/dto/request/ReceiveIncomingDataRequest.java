package com.reportplatform.core.incomingdata.interfaces.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Endpoint push data — dùng bởi Provider (authenticated qua API key).
 * TenantId + ProviderId thực tế nên lấy từ SecurityContext (ApiKeyAuthFilter);
 * ở đây expose ra body cho đơn giản MVP — có thể siết chặt sau.
 */
public record ReceiveIncomingDataRequest(
        @NotNull UUID tenantId,
        @NotNull UUID providerId,
        @NotBlank @Size(max = 128) String correlationId,
        @NotBlank String payloadJson
) {}
