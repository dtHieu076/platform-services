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
    private String tenantCode; // Bổ sung trường này cho FE hiển thị
    private String apiKey;
    private String apiKeyPrefix;
    private Integer requestRateLimitPerMin; // Bổ sung thông số rate limit
    private Integer maxConcurrentJobs; // Bổ sung thông số concurrent
    private Integer maxJobsPerDay; // Bổ sung thông số quota ngày
    private ConsumerRegistrationEntity.ConsumerStatus status;
    private Instant createdAt;
}