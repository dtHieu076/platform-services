package com.workflowplatform.core.platform.persistence.config;

import com.workflowplatform.core.platform.persistence.id.UuidIdGeneratorAdapter;
import com.workflowplatform.core.shared.application.port.out.IdGeneratorPort;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides replaceable technical persistence primitives. */
@Configuration
public class PersistenceFoundationConfig {
    @Bean
    @ConditionalOnMissingBean(IdGeneratorPort.class)
    IdGeneratorPort idGeneratorPort() {
        return new UuidIdGeneratorAdapter();
    }
}
