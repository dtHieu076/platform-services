package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.QueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.InMemoryQueueAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QueueConfig {

  @Bean
  QueuePort queuePort() {
    return new InMemoryQueueAdapter();
  }
}
