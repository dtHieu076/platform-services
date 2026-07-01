package com.yourplatform.core.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.infrastructure.kafka.events.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Default implementation of {@link KafkaProducerService} backed by
 * {@link KafkaTemplate}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProducerServiceImpl implements KafkaProducerService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${platform.kafka.domain-events-topic:platform.domain-events}")
    private String domainEventsTopic;

    @Override
    public void publish(DomainEvent event) {
        try {
            // Step 1: serialize the typed event to JSON
            String payload = objectMapper.writeValueAsString(event);
            // Step 2: publish using the event type as the partition key (keeps ordering per event type)
            kafkaTemplate.send(domainEventsTopic, event.getEventType(), payload);
        } catch (Exception ex) {
            // Step 3: domain-event publication failures must not break the calling business transaction
            log.error("Failed to publish domain event [{}]", event.getEventType(), ex);
        }
    }

    @Override
    public void publishRaw(String topic, String key, String jsonPayload) {
        try {
            // Step 1: publish the pre-serialized payload directly
            kafkaTemplate.send(topic, key, jsonPayload);
        } catch (Exception ex) {
            log.error("Failed to publish raw message to topic [{}]", topic, ex);
        }
    }
}
