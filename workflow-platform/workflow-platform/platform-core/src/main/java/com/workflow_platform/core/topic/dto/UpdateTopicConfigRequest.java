package com.workflow_platform.core.topic.dto;

import lombok.Value;
import java.math.BigDecimal;

@Value
public class UpdateTopicConfigRequest {
    int lockTimeoutMs;
    int retryMaxCount;
    String retryBackoffStrategy;
    int retryInitialIntervalMs;
    BigDecimal retryBackoffMultiplier;
    Integer retryMaxIntervalMs;
}
