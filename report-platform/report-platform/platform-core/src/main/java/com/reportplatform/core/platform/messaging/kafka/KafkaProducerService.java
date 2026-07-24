package com.reportplatform.core.platform.messaging.kafka;

import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {
    public void send(String topic, Object event) {
        // Mock Kafka event publishing
    }
}
