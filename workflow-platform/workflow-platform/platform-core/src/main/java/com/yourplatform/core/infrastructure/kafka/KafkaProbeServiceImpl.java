package com.yourplatform.core.infrastructure.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.requestreply.RequestReplyFuture;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Default implementation of {@link KafkaProbeService} using Spring Kafka's
 * {@link ReplyingKafkaTemplate}, which natively implements the request/reply
 * correlation pattern needed for a synchronous-looking health probe.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProbeServiceImpl implements KafkaProbeService {

    private final ReplyingKafkaTemplate<String, String, String> replyingKafkaTemplate;

    @Override
    public boolean probe(String commandTopic, Duration timeout) {
        try {
            // Step 1: build a probe request record ("PING" payload is enough for a liveness probe)
            ProducerRecord<String, String> record = new ProducerRecord<>(commandTopic, "probe", "PING");

            // Step 2: send and wait for a correlated reply within the given timeout
            RequestReplyFuture<String, String, String> future = replyingKafkaTemplate.sendAndReceive(record);
            ConsumerRecord<String, String> response = future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);

            // Step 3: any non-null response counts as a successful probe
            return response != null;
        } catch (Exception ex) {
            log.warn("Kafka probe to topic [{}] failed or timed out", commandTopic, ex);
            return false;
        }
    }
}
