package com.reportplatform.sdk.spring;

import com.reportplatform.sdk.PlatformClient;
import com.reportplatform.sdk.config.PlatformConfig;
import com.reportplatform.sdk.config.RetryPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(PlatformProperties.class)
public class PlatformAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(PlatformClient.class)
    public PlatformClient platformClient(PlatformProperties props) {
        PlatformConfig config = PlatformConfig.builder()
                .baseUrl(props.getBaseUrl())
                .apiKey(props.getApiKey())
                .timeoutMs(props.getTimeoutMs())
                .retryPolicy(RetryPolicy.builder()
                        .maxAttempts(props.getMaxAttempts())
                        .initialBackoffMs(props.getInitialBackoffMs())
                        .multiplier(props.getBackoffMultiplier())
                        .build())
                .build();
        return new PlatformClient(config);
    }
}
