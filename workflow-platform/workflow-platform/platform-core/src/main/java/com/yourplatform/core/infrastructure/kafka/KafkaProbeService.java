package com.yourplatform.core.infrastructure.kafka;

import java.time.Duration;

/**
 * Sends a request/reply probe message over Kafka to check whether a
 * satellite service using the Kafka communication channel is responsive
 * (UC-39 Kafka branch).
 */
public interface KafkaProbeService {

    /**
     * Sends a probe message to the given command topic and waits up to the
     * given timeout for a reply on the platform's probe-reply topic.
     *
     * @return true if a reply was received within the timeout, false otherwise
     */
    boolean probe(String commandTopic, Duration timeout);
}
