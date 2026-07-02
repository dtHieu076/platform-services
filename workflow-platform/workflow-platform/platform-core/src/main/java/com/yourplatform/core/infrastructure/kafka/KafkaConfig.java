package com.yourplatform.core.infrastructure.kafka;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.*;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.support.TopicPartitionOffset;
import org.springframework.context.annotation.Primary;

import java.util.HashMap;
import java.util.Map;

/**
 * Producer/consumer factory configuration for both the internal domain-event
 * topic (webhook/alert fan-out) and the request/reply Kafka health-probe
 * channel used by
 * {@link com.yourplatform.core.infrastructure.kafka.KafkaProbeService}.
 */
@Configuration
public class KafkaConfig {

    @Bean
    public ProducerFactory<String, String> producerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        // Step 1: Create properties map for the Kafka producer factory
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

        // Step 2: Return a new default producer factory instance
        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    @Primary
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        // Step 1: Create a standard KafkaTemplate instance
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, String> probeConsumerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        // Step 1: Create properties map for the diagnostic probe consumer factory
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, "platform-core-kafka-probe");

        // Step 2: Return a new default consumer factory instance
        return new DefaultKafkaConsumerFactory<>(config);
    }

    @Bean
    public KafkaMessageListenerContainer<String, String> probeReplyContainer(
            ConsumerFactory<String, String> probeConsumerFactory,
            @Value("${platform.kafka.probe-reply-topic:platform.probe.replies}") String replyTopic) {
        // Step 1: Configure container properties with a fixed topic partition
        // (partition 0) and default committed offset by explicitly casting null to Long
        // to avoid constructor ambiguity
        ContainerProperties containerProperties = new ContainerProperties(
                new TopicPartitionOffset(replyTopic, 0, (Long) null));

        // Step 2: Return a new message listener container instance
        return new KafkaMessageListenerContainer<>(probeConsumerFactory, containerProperties);
    }

    @Bean
    public ReplyingKafkaTemplate<String, String, String> replyingKafkaTemplate(
            ProducerFactory<String, String> producerFactory,
            KafkaMessageListenerContainer<String, String> probeReplyContainer) {
        // Step 1: Instantiate the replying template with the target container and
        // producer factory
        return new ReplyingKafkaTemplate<>(producerFactory, probeReplyContainer);
    }
}