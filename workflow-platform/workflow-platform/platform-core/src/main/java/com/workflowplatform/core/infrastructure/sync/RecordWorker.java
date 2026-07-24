package com.workflowplatform.core.infrastructure.sync;

import com.fasterxml.jackson.databind.JsonNode;
import com.workflowplatform.core.infrastructure.sync.handler.RecordHandler;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sequential worker chạy trên 1 Virtual Thread duy nhất.
 *
 * - CHỈ 1 worker - giữ global ordering theo Zeebe position.
 * - Handler được inject qua List<RecordHandler>, map theo valueType.
 * - Nếu chưa có handler cho 1 valueType → skip (không lỗi).
 *
 * Handler đã có sẵn trong package handler/:
 * - ProcessInstanceRecordHandler → PROCESS_INSTANCE (PROCESS)
 * - ElementRecordHandler → PROCESS_INSTANCE (element khác)
 * - JobRecordHandler → JOB
 * - IncidentRecordHandler → INCIDENT
 * - VariableRecordHandler → VARIABLE
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecordWorker {

    private final IngestionQueue queue;
    private final List<RecordHandler> handlerList;

    private Map<String, RecordHandler> handlerMap;
    private Thread workerThread;
    private volatile boolean running = true;

    @PostConstruct
    public void init() {
        handlerMap = new HashMap<>();
        for (RecordHandler h : handlerList) {
            handlerMap.put(h.getValueType(), h);
        }
        log.info("Đã đăng ký {} handler(s): {}",
                handlerMap.size(), handlerMap.keySet());

        this.workerThread = Thread.ofVirtual()
                .name("zeebe-webhook-worker")
                .start(this::workerLoop);

        log.info("RecordWorker started on virtual thread");
    }

    @PreDestroy
    public void shutdown() {
        running = false;
        if (workerThread != null) {
            workerThread.interrupt();
        }
        log.info("RecordWorker stopped");
    }

    private void workerLoop() {
        while (running && !Thread.currentThread().isInterrupted()) {
            IngestionQueue.IngestTask task = null;
            try {
                task = queue.take();
                processBatch(task.records());
                task.persistenceFuture().complete(null);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                if (task != null) {
                    task.persistenceFuture().completeExceptionally(e);
                }
                break;
            } catch (Exception e) {
                log.error("Lỗi khi xử lý batch", e);
                if (task != null) {
                    task.persistenceFuture().completeExceptionally(e);
                }
            }
        }
    }

    private void processBatch(List<JsonNode> records) {
        for (JsonNode record : records) {
            processRecord(record);
        }
    }

    private void processRecord(JsonNode record) {
        String recordType = record.path("recordType").asText();
        if ("COMMAND".equals(recordType) || "COMMAND_REJECTION".equals(recordType)) {
            return;
        }

        String valueType = record.path("valueType").asText();
        String intent = record.path("intent").asText();

        RecordHandler handler = handlerMap.get(valueType);
        if (handler == null) {
            log.trace("Chưa có handler cho valueType={}, skip", valueType);
            return;
        }

        try {
            handler.handle(record, intent);
        } catch (Exception e) {
            log.error("Handler {} failed for intent={}",
                    handler.getClass().getSimpleName(), intent, e);
            throw e;
        }
    }
}
