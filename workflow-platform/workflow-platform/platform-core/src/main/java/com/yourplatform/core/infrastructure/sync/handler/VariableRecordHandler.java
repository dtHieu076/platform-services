package com.yourplatform.core.infrastructure.sync.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.yourplatform.core.processinstance.ProcessInstanceVariableEntity;
import com.yourplatform.core.processinstance.ProcessInstanceVariableRepository;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class VariableRecordHandler {

    private final ProcessInstanceVariableRepository variableRepository;
    private final ProcessInstanceRepository processInstanceRepository;

    public void handle(JsonNode record, String intent) {
        if (!"CREATED".equals(intent) && !"UPDATED".equals(intent))
            return;

        JsonNode value = record.path("value");
        long processInstanceKey = value.path("processInstanceKey").asLong();
        long scopeKey = value.path("scopeKey").asLong();
        String name = value.path("name").asText();
        String val = value.path("value").asText(); // raw json string in Zeebe record

        processInstanceRepository.findByZeebeProcessInstanceKey(processInstanceKey).ifPresent(pi -> {
            ProcessInstanceVariableEntity varEntity = variableRepository
                    .findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(pi.getId(), name, scopeKey)
                    .orElseGet(ProcessInstanceVariableEntity::new);

            varEntity.setProcessInstanceId(pi.getId());
            varEntity.setVariableName(name);
            varEntity.setCurrentValue(val);
            varEntity.setScopeElementInstanceKey(scopeKey);
            varEntity.setUpdatedAt(Instant.now());

            variableRepository.save(varEntity);
            log.debug("Synced variable {} for instance {}", name, processInstanceKey);
        });
    }
}