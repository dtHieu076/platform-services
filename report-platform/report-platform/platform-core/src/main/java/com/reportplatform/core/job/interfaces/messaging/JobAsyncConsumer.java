package com.reportplatform.core.job.interfaces.messaging;

import com.reportplatform.core.job.application.command.ProcessJobCommand;
import com.reportplatform.core.job.application.port.in.ProcessJobUseCase;
import com.reportplatform.core.job.infrastructure.messaging.KafkaAsyncDispatcherAdapter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

/**
 * §6 R6 — Driving adapter (Kafka listener) trong interfaces/messaging.
 * Mỏng: nhận message → gọi ProcessJobUseCase. Không có business logic.
 *
 * <p>Payload là {@link KafkaAsyncDispatcherAdapter.JobAsyncMessage} (record {jobId}).
 */
@Component
public class JobAsyncConsumer {

    private static final Logger log = LoggerFactory.getLogger(JobAsyncConsumer.class);

    private final ProcessJobUseCase processJobUseCase;

    public JobAsyncConsumer(ProcessJobUseCase processJobUseCase) {
        this.processJobUseCase = Objects.requireNonNull(processJobUseCase);
    }

    @KafkaListener(
            topics = KafkaAsyncDispatcherAdapter.TOPIC,
            groupId = "${report-job.kafka.group-id:report-job-processor}")
    public void onMessage(KafkaAsyncDispatcherAdapter.JobAsyncMessage message) {
        Objects.requireNonNull(message, "message");
        try {
            UUID jobId = UUID.fromString(message.jobId());
            processJobUseCase.execute(new ProcessJobCommand(jobId));
        } catch (RuntimeException ex) {
            // ProcessJob đã handle fail nội bộ (set job FAILED, webhook, retry scheduler).
            // Ở đây chỉ log — KHÔNG rethrow để tránh Kafka redeliver gây double-process.
            log.error("Failed to process async job message {}: {}", message.jobId(), ex.getMessage(), ex);
        }
    }
}
