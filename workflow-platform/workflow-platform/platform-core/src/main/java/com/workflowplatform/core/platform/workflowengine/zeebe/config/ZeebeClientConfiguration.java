package com.workflowplatform.core.platform.workflowengine.zeebe.config;

import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "workflow.engine.type", havingValue = "zeebe", matchIfMissing = true)
public class ZeebeClientConfiguration {

  @Bean
  @ConditionalOnMissingBean(ZeebeClient.class)
  ZeebeClient zeebeClient() {
    return ZeebeClient.newClientBuilder()
        .usePlaintext()
        .maxMessageSize(64 * 1024 * 1024) // 64 MB
        .build();
  }
}
