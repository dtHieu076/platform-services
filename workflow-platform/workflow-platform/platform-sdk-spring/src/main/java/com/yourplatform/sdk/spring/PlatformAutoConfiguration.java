package com.yourplatform.sdk.spring;

import com.yourplatform.sdk.PlatformClient;
import com.yourplatform.sdk.config.PlatformConfig;
import com.yourplatform.sdk.config.RetryPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configures a single {@link PlatformClient} bean from "platform.*" properties.
 * Any consumer can override by declaring their own PlatformClient bean
 * (@ConditionalOnMissingBean backs off automatically).
 */
@AutoConfiguration
@EnableConfigurationProperties(PlatformProperties.class)
@ConditionalOnProperty(prefix = "platform", name = "url")
public class PlatformAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public PlatformClient platformClient(PlatformProperties properties) {
        PlatformConfig config = PlatformConfig.builder()
                .url(properties.getUrl())
                .apiKey(properties.getApiKey())
                .environment(properties.getEnvironment())
                .timeout(properties.getTimeout())
                .longPollTimeout(properties.getLongPollTimeout())
                .retryPolicy(RetryPolicy.builder()
                        .maxAttempts(properties.getRetry().getMaxAttempts())
                        .backoff(properties.getRetry().getBackoff())
                        .build())
                .build();

        return new PlatformClient(config);
    }
}
