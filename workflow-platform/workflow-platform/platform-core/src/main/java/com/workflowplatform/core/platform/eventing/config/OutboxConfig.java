package com.workflowplatform.core.platform.eventing.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.eventing.outbox.adapter.JpaOutboxAdapter;
import com.workflowplatform.core.platform.eventing.outbox.relay.OutboxEventDeserializer;
import com.workflowplatform.core.platform.eventing.outbox.relay.OutboxRelay;
import com.workflowplatform.core.platform.eventing.outbox.repository.OutboxEventSpringDataRepository;
import com.workflowplatform.core.platform.eventing.outbox.worker.OutboxRelayWorker;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.port.EventPublisher;
import com.workflowplatform.core.shared.port.OutboxPort;
import com.workflowplatform.core.shared.port.UnitOfWorkPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OutboxConfig {

  @Bean
  @ConditionalOnMissingBean(OutboxPort.class)
  OutboxPort outboxPort(OutboxEventSpringDataRepository repository, ObjectMapper objectMapper) {
    return new JpaOutboxAdapter(repository, objectMapper);
  }

  @Bean
  OutboxEventDeserializer outboxEventDeserializer(ObjectMapper objectMapper) {
    return new OutboxEventDeserializer(objectMapper);
  }

  @Bean
  OutboxRelay outboxRelay(
      OutboxEventSpringDataRepository repository,
      OutboxEventDeserializer deserializer,
      EventPublisher publisher,
      UnitOfWorkPort unitOfWork,
      ClockPort clock,
      @Value("${platform.outbox.batch-size:100}") int batchSize,
      @Value("${platform.outbox.max-attempts:10}") int maxAttempts) {
    return new OutboxRelay(
        repository, deserializer, publisher, unitOfWork, clock, batchSize, maxAttempts);
  }

  @Bean
  OutboxRelayWorker outboxRelayWorker(OutboxRelay relay) {
    return new OutboxRelayWorker(relay);
  }
}
