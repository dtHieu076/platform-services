package com.workflowplatform.core.platform.eventing.config;

import com.workflowplatform.core.platform.eventing.adapter.SpringEventPublisherAdapter;
import com.workflowplatform.core.shared.application.port.out.EventPublisher;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EventingConfig {
    @Bean
    @ConditionalOnMissingBean(EventPublisher.class)
    EventPublisher eventPublisher(ApplicationEventPublisher publisher) {
        return new SpringEventPublisherAdapter(publisher);
    }
}
