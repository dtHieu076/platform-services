package com.workflowplatform.core.platform.http.wiring;

import com.workflowplatform.core.platform.http.adapter.RestTemplateHttpProbeService;
import com.workflowplatform.core.platform.http.api.HttpProbeService;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HttpProbeConfig {
    @Bean
    @ConditionalOnMissingBean(HttpProbeService.class)
    HttpProbeService httpProbeService(
            @Value("${platform.http.probe-default-timeout-ms:5000}") long timeoutMillis) {
        if (timeoutMillis < 1) {
            throw new IllegalArgumentException("HTTP_PROBE_DEFAULT_TIMEOUT_MUST_BE_POSITIVE");
        }
        return new RestTemplateHttpProbeService(Duration.ofMillis(timeoutMillis));
    }
}
