package com.yourplatform.core.infrastructure.kafka;

import com.yourplatform.core.infrastructure.kafka.events.DomainEvent;

/**
 * Publishes internal domain events used by {@link com.yourplatform.core.webhook.WebhookDispatcher}
 * and the alert-rule evaluator. Feature services never build Kafka producers
 * themselves — they call {@link #publish(DomainEvent)}.
 */
public interface KafkaProducerService {

    /** Publishes a typed domain event to the platform's internal events topic. */
    void publish(DomainEvent event);

    /** Publishes a raw JSON payload to an arbitrary topic (used for service-facing Kafka command channels). */
    void publishRaw(String topic, String key, String jsonPayload);
}
