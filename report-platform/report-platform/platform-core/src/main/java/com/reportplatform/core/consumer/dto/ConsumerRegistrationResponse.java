package com.reportplatform.core.consumer.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.consumer.ConsumerRegistrationEntity;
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
public class ConsumerRegistrationResponse {
    private UUID id;
    private UUID tenantId;
    private String apiKey;
    private String apiKeyPrefix;
    private ConsumerRegistrationEntity.ConsumerStatus status;
    private Instant createdAt;
}
