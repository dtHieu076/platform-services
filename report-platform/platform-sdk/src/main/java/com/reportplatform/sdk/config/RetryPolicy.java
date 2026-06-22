package com.reportplatform.sdk.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetryPolicy {
    @Builder.Default
    private int maxAttempts = 3;
    @Builder.Default
    private long initialBackoffMs = 1000L;
    @Builder.Default
    private double multiplier = 2.0;
}
