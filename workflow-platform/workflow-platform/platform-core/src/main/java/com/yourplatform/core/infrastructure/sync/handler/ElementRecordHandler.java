package com.yourplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.core.processinstance.ProcessInstanceElementEntity;
import com.yourplatform.core.processinstance.ProcessInstanceElementRepository;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ElementRecordHandler {

    private final ProcessInstanceElementRepository elementRepository;
    private final ProcessInstanceRepository processInstanceRepository;

    public void handle(JsonNode record, String intent) {
        long elementInstanceKey = record.path("key").asLong();
        JsonNode value = record.path("value");
        long processInstanceKey = value.path("processInstanceKey").asLong();

        if ("ELEMENT_ACTIVATING".equals(intent) || "ELEMENT_ACTIVATED".equals(intent)) {
            elementRepository.findByProcessInstanceIdAndElementInstanceKeyAndState(
                    null, elementInstanceKey, "active" // Tìm by key là đủ do key là UNIQUE
            ).orElseGet(() -> {
                ProcessInstanceElementEntity entity = new ProcessInstanceElementEntity();
                entity.setElementInstanceKey(elementInstanceKey);
                entity.setElementId(value.path("elementId").asText());
                entity.setElementType(value.path("bpmnElementType").asText());
                entity.setState("active");
                entity.setEnteredAt(Instant.now());

                processInstanceRepository.findByZeebeProcessInstanceKey(processInstanceKey)
                        .ifPresent(pi -> entity.setProcessInstanceId(pi.getId()));

                if (entity.getProcessInstanceId() != null) {
                    return elementRepository.save(entity);
                }
                return null;
            });
        } else if ("ELEMENT_COMPLETED".equals(intent) || "ELEMENT_TERMINATED".equals(intent)) {
            elementRepository.findByProcessInstanceIdAndElementInstanceKeyAndState(null, elementInstanceKey, "active")
                    .ifPresent(e -> {
                        e.setState("ELEMENT_COMPLETED".equals(intent) ? "completed" : "terminated");
                        e.setExitedAt(Instant.now());
                        elementRepository.save(e);
                    });
        }
    }
}