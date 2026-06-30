package com.workflow_platform.sdk.spring;

import com.workflow_platform.sdk.PlatformClient;
import com.workflow_platform.sdk.config.PlatformConfig;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PlatformProperties.class)
public class PlatformAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public PlatformClient platformClient(PlatformProperties properties) {
        PlatformConfig config = PlatformConfig.builder()
                .url(properties.getUrl())
                .apiKey(properties.getApiKey())
                .timeout(properties.getTimeout())
                .build();
        return new PlatformClient(config);
    }
}
