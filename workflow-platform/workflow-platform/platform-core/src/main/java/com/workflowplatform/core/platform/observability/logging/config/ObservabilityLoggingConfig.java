package com.workflowplatform.core.platform.observability.logging.config;

import com.workflowplatform.core.platform.observability.logging.context.MdcCorrelationContextAdapter;
import com.workflowplatform.core.platform.observability.logging.filter.CorrelationIdFilter;
import com.workflowplatform.core.platform.observability.logging.filter.RequestLoggingFilter;
import com.workflowplatform.core.shared.application.context.CorrelationContextPort;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ObservabilityLoggingConfig {
    @Bean
    CorrelationIdFilter correlationIdFilter() {
        return new CorrelationIdFilter();
    }

    @Bean
    RequestLoggingFilter requestLoggingFilter() {
        return new RequestLoggingFilter();
    }

    @Bean
    @ConditionalOnMissingBean(CorrelationContextPort.class)
    CorrelationContextPort correlationContextPort() {
        return new MdcCorrelationContextAdapter();
    }
}
