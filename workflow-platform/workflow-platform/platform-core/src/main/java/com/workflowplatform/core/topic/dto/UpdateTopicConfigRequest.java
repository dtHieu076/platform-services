package com.workflowplatform.core.topic.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTopicConfigRequest {
    private Integer lockTimeoutMs;
    private Integer retryMaxCount;
    private String retryBackoffStrategy; // fixed | exponential
    private Integer retryInitialIntervalMs;
    private BigDecimal retryBackoffMultiplier;
    private Integer retryMaxIntervalMs;
}
