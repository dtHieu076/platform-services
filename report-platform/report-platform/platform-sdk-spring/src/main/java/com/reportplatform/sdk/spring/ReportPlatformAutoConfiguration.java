package com.reportplatform.sdk.spring;

import com.reportplatform.sdk.ReportPlatformClient;
import com.reportplatform.sdk.config.ReportPlatformConfig;
import com.reportplatform.sdk.config.RetryPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(ReportPlatformProperties.class)
public class ReportPlatformAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(ReportPlatformClient.class)
    public ReportPlatformClient reportPlatformClient(ReportPlatformProperties props) {
        ReportPlatformConfig config = ReportPlatformConfig.builder()
                .baseUrl(props.getBaseUrl())
                .apiKey(props.getApiKey())
                .timeoutMs(props.getTimeoutMs())
                .retryPolicy(RetryPolicy.builder()
                        .maxAttempts(props.getMaxAttempts())
                        .initialBackoffMs(props.getInitialBackoffMs())
                        .multiplier(props.getBackoffMultiplier())
                        .build())
                .build();
        return new ReportPlatformClient(config);
    }
}
