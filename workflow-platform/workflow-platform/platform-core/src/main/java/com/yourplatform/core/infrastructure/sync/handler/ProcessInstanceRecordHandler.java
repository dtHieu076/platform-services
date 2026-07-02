package com.yourplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessInstanceRecordHandler {

    private final ProcessInstanceRepository processInstanceRepository;

    public void handle(JsonNode record, String intent) {
        long processInstanceKey = record.path("key").asLong();
        log.debug("Syncing Process Instance {}: {}", processInstanceKey, intent);

        // Cập nhật trạng thái Process Instance dựa trên intent
        processInstanceRepository.findByZeebeProcessInstanceKey(processInstanceKey).ifPresent(pi -> {
            switch (intent) {
                case "ELEMENT_COMPLETED":
                    pi.setStatus("completed");
                    pi.setEndTime(java.time.Instant.now());
                    break;
                case "ELEMENT_TERMINATED":
                    if (!"terminated".equals(pi.getStatus())) {
                        pi.setStatus("terminated");
                        pi.setEndTime(java.time.Instant.now());
                    }
                    break;
                case "ELEMENT_ACTIVATED":
                    if (!"running".equals(pi.getStatus()) && !"suspended".equals(pi.getStatus())) {
                        pi.setStatus("running");
                    }
                    break;
            }
            processInstanceRepository.save(pi);
        });
    }
}