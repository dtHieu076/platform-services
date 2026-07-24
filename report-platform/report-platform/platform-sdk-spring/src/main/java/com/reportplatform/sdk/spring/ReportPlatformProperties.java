package com.reportplatform.sdk.spring;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "reportplatform.client")
public class ReportPlatformProperties {
    private String baseUrl;
    private String apiKey;
    private int timeoutMs = 30000;
    private int maxAttempts = 3;
    private long initialBackoffMs = 1000L;
    private double backoffMultiplier = 2.0;
}
