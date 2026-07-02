package com.yourplatform.sdk.spring;

import com.yourplatform.sdk.WorkflowPlatformClient;
import com.yourplatform.sdk.config.PlatformConfig;
import com.yourplatform.sdk.config.RetryPolicy;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configures a single {@link WorkflowPlatformClient} bean from
 * "platform.*" properties.
 * Any consumer can override by declaring their own WorkflowPlatformClient bean
 * (@ConditionalOnMissingBean backs off automatically).
 */
@AutoConfiguration
@EnableConfigurationProperties(PlatformProperties.class)
@ConditionalOnProperty(prefix = "platform", name = "url")
public class PlatformAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public WorkflowPlatformClient platformClient(PlatformProperties properties) {
        // Step 1: Map auto-configuration properties to standard PlatformConfig instance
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

        // Step 2: Build and return the singleton WorkflowPlatformClient bean instance
        return new WorkflowPlatformClient(config);
    }
}