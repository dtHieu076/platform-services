package com.reportplatform.core.provider.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProviderRegistrationResponse {
    private UUID id;
    private UUID tenantId;
    private String tenantCode; // Bổ sung trường này
    private String callbackUrl;
    private String apiKey;
    private String apiKeyPrefix;
    private ProviderRegistrationEntity.ProviderStatus status;
    private Instant createdAt;
}