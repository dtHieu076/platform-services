package com.reportplatform.core.consumer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterConsumerRequest {

    @NotNull(message = "tenantId is required")
    private java.util.UUID tenantId;

    @Positive(message = "requestRateLimitPerMin must be positive")
    @Builder.Default
    private Integer requestRateLimitPerMin = 120;

    @Positive(message = "maxConcurrentJobs must be positive")
    @Builder.Default
    private Integer maxConcurrentJobs = 20;

    @Positive(message = "maxJobsPerDay must be positive")
    @Builder.Default
    private Integer maxJobsPerDay = 5000;
}
