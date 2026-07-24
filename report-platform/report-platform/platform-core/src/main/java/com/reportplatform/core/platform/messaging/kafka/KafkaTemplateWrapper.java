package com.reportplatform.core.platform.messaging.kafka;

import org.springframework.stereotype.Component;

import java.util.Objects;

/** Wrapper gửi message Kafka ở tầng platform. */
@Component
public class KafkaTemplateWrapper {
    private final KafkaProducerService producer;
    public KafkaTemplateWrapper(KafkaProducerService producer) { this.producer = Objects.requireNonNull(producer); }
    /** key dùng cho partitioning/log; producer mock bỏ qua nhưng giữ contract. */
    public void send(String topic, String key, Object payload) { producer.send(topic, payload); }
}
