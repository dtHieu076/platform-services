package com.reportplatform.core.provider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterProviderRequest {

    @NotNull(message = "tenantId is required")
    private java.util.UUID tenantId;

    @NotBlank(message = "callbackUrl is required")
    @URL(message = "callbackUrl must be a valid URL")
    @Size(max = 512, message = "callbackUrl must not exceed 512 characters")
    private String callbackUrl;

    @Positive(message = "maxAttempts must be positive")
    private Integer maxAttempts;

    @Positive(message = "initialBackoffMs must be positive")
    private Integer initialBackoffMs;

    @Positive(message = "backoffMultiplier must be positive")
    private BigDecimal backoffMultiplier;

    @Positive(message = "timeoutMs must be positive")
    private Integer timeoutMs;

    @Positive(message = "pullRateLimitPerMin must be positive")
    @Builder.Default
    private Integer pullRateLimitPerMin = 60;

    @Positive(message = "maxPayloadBytes must be positive")
    @Builder.Default
    private Long maxPayloadBytes = 5242880L;
}
