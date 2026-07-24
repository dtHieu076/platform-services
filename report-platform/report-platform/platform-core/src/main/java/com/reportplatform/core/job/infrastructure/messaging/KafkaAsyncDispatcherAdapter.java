package com.reportplatform.core.job.infrastructure.messaging;

import com.reportplatform.core.job.application.port.out.AsyncDispatcherPort;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.platform.messaging.kafka.KafkaTemplateWrapper;

import java.util.Objects;

/**
 * Impl {@link AsyncDispatcherPort} bằng Kafka. Publish message {jobId} lên topic
 * {@code report.job.async}. Consumer là {@code JobAsyncConsumer}.
 *
 * <p>platform.messaging.kafka.KafkaTemplateWrapper BẮT BUỘC expose:
 * <pre>void send(String topic, String key, Object payload);</pre>
 */
public final class KafkaAsyncDispatcherAdapter implements AsyncDispatcherPort {

    public static final String TOPIC = "report.job.async";

    private final KafkaTemplateWrapper kafka;

    public KafkaAsyncDispatcherAdapter(KafkaTemplateWrapper kafka) {
        this.kafka = Objects.requireNonNull(kafka);
    }

    @Override
    public void dispatch(JobId jobId) {
        // Payload đơn giản: chỉ jobId string. Consumer sẽ load full job từ DB.
        kafka.send(TOPIC, jobId.value().toString(), new JobAsyncMessage(jobId.value().toString()));
    }

    /** DTO message Kafka. */
    public record JobAsyncMessage(String jobId) {}
}
