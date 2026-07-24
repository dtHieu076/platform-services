package com.reportplatform.sdk.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportPlatformConfig {
    private String baseUrl;
    private String apiKey;
    @Builder.Default
    private int timeoutMs = 30000;
    @Builder.Default
    private RetryPolicy retryPolicy = new RetryPolicy();
}
