package com.yourplatform.core.infrastructure.sync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.infrastructure.sync.handler.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Lắng nghe các Record được đẩy ra từ Zeebe Exporter qua Kafka.
 * Phân loại record dựa trên 'valueType' và định tuyến tới các Handler tương
 * ứng.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ZeebeRecordListener {

    private final ObjectMapper objectMapper;
    private final ProcessInstanceRecordHandler processInstanceHandler;
    private final ElementRecordHandler elementHandler;
    private final VariableRecordHandler variableHandler;
    private final JobRecordHandler jobHandler;
    private final IncidentRecordHandler incidentHandler;
    private final SyncCheckpointService checkpointService;

    @KafkaListener(topics = "${platform.engine.zeebe.exporter.kafka_topic:zeebe-records}", groupId = "${spring.kafka.consumer.group-id:platform-core-sync-consumer}", containerFactory = "kafkaListenerContainerFactory")
    public void consume(String message, Acknowledgment ack) {
        try {
            JsonNode record = objectMapper.readTree(message);
            String valueType = record.path("valueType").asText();
            String intent = record.path("intent").asText();
            int partitionId = record.path("partitionId").asInt();
            long position = record.path("position").asLong();

            // Bỏ qua các record không quan trọng (VD: command bị reject)
            if ("COMMAND".equals(record.path("recordType").asText())) {
                ack.acknowledge();
                return;
            }

            switch (valueType) {
                case "PROCESS_INSTANCE":
                    // Record của Process Instance hoặc Element (Activity)
                    if (isProcessInstanceEvent(record)) {
                        processInstanceHandler.handle(record, intent);
                    } else {
                        elementHandler.handle(record, intent);
                    }
                    break;
                case "VARIABLE":
                    variableHandler.handle(record, intent);
                    break;
                case "JOB":
                    jobHandler.handle(record, intent);
                    break;
                case "INCIDENT":
                    incidentHandler.handle(record, intent);
                    break;
                default:
                    log.trace("Ignored record valueType: {}", valueType);
            }

            // Lưu checkpoint để resume khi restart
            checkpointService.saveCheckpoint(partitionId, position);
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to process Zeebe record: {}", message, e);
            // Throw exception để Kafka Consumer trigger cơ chế retry
            throw new RuntimeException("Error processing Zeebe record", e);
        }
    }

    private boolean isProcessInstanceEvent(JsonNode record) {
        // Trong Zeebe, PROCESS_INSTANCE valueType dùng chung cho cả Process (root) và
        // Element (child)
        // Nếu bpmnElementType là PROCESS thì đó là root instance.
        JsonNode value = record.path("value");
        return "PROCESS".equals(value.path("bpmnElementType").asText());
    }
}