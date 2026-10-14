package com.workflowplatform.core.processinstance.service.impl;

import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceElementRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceRecordRequest;
import com.workflowplatform.core.processinstance.dto.request.SyncProcessInstanceVariableRecordRequest;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceVariableResponse;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceElementEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceVariableEntity;
import com.workflowplatform.core.processinstance.mapper.ProcessInstanceMapper;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceElementRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceVariableRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceSyncService;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcessInstanceSyncServiceImpl implements ProcessInstanceSyncService {

  private static final Logger LOG = LoggerFactory.getLogger(ProcessInstanceSyncServiceImpl.class);

  private final ProcessInstanceRepository instances;
  private final ProcessInstanceElementRepository elements;
  private final ProcessInstanceVariableRepository variables;

  // ============================================================
  // 1. INSTANCE LIFECYCLE
  // ============================================================

  @Override
  public ProcessInstanceResponse syncInstance(SyncProcessInstanceRecordRequest request) {
    Objects.requireNonNull(request, "request");

    ProcessInstanceEntity current =
        instances.findByZeebeProcessInstanceKey(request.zeebeProcessInstanceKey()).orElse(null);

    if (current == null) {
      LOG.warn(
          "Skip PROCESS sync for unknown zeebeKey={} intent={} position={} — "
              + "instance not yet persisted by Core",
          request.zeebeProcessInstanceKey(),
          request.lifecycleState(),
          request.position());
      return null;
    }

    Instant at = request.occurredAt() == null ? Instant.now() : request.occurredAt();

    applyInstanceLifecycle(current, request.lifecycleState(), at);

    ProcessInstanceEntity saved = instances.save(current);
    LOG.debug(
        "Synced PROCESS zeebeKey={} -> status={}",
        request.zeebeProcessInstanceKey(),
        saved.getStatus());
    return ProcessInstanceMapper.toResponse(saved);
  }

  private void applyInstanceLifecycle(ProcessInstanceEntity current, String lifecycle, Instant at) {

    if (lifecycle == null) {
      return;
    }
    switch (lifecycle) {
      case "ELEMENT_COMPLETED" -> current.complete(at);
      case "ELEMENT_TERMINATED" -> current.terminate("Terminated in Zeebe", at);
      default -> {
        // no-op
      }
    }
  }

  // ============================================================
  // 2. ELEMENT LIFECYCLE
  // ============================================================

  @Override
  public ProcessInstanceElementResponse syncElement(
      SyncProcessInstanceElementRecordRequest request) {

    Objects.requireNonNull(request, "request");

    Long key = request.elementInstanceKey();
    if (key == null || key <= 0) {
      return null;
    }

    String state = normalizeElementState(request.lifecycleState());

    ProcessInstanceElementEntity existing = elements.findByElementInstanceKey(key).orElse(null);

    if (existing != null
        && request.position() > 0
        && existing.getPosition() >= request.position()) {
      LOG.trace(
          "Skip stale element key={} existingPos={} incomingPos={}",
          key,
          existing.getPosition(),
          request.position());
      return ProcessInstanceMapper.toElementResponse(existing);
    }

    Instant at = request.occurredAt() == null ? Instant.now() : request.occurredAt();

    ProcessInstanceElementEntity entity =
        existing != null ? existing : new ProcessInstanceElementEntity();

    if (existing == null) {
      entity.setId(UUID.randomUUID());
    }
    entity.setProcessInstanceId(request.processInstanceId());
    entity.setElementInstanceKey(key);
    entity.setElementId(request.elementId());
    entity.setElementName(request.elementName());
    entity.setElementType(request.elementType());
    entity.setPosition(request.position());

    switch (state) {
      case ProcessInstanceElementEntity.STATE_ACTIVE -> entity.activate(at);
      case ProcessInstanceElementEntity.STATE_COMPLETED -> entity.complete(at);
      case ProcessInstanceElementEntity.STATE_TERMINATED -> entity.terminate(at);
      default -> {
        // no-op
      }
    }

    return ProcessInstanceMapper.toElementResponse(elements.save(entity));
  }

  private String normalizeElementState(String lifecycle) {
    if (lifecycle == null) {
      return ProcessInstanceElementEntity.STATE_ACTIVE;
    }
    return switch (lifecycle) {
      case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> ProcessInstanceElementEntity.STATE_ACTIVE;
      case "ELEMENT_COMPLETING", "ELEMENT_COMPLETED", "SEQUENCE_FLOW_TAKEN" ->
          ProcessInstanceElementEntity.STATE_COMPLETED;
      case "ELEMENT_TERMINATING", "ELEMENT_TERMINATED" ->
          ProcessInstanceElementEntity.STATE_TERMINATED;
      default -> ProcessInstanceElementEntity.STATE_ACTIVE;
    };
  }

  // ============================================================
  // 3. VARIABLE
  // ============================================================

  @Override
  public ProcessInstanceVariableResponse syncVariable(
      SyncProcessInstanceVariableRecordRequest request) {

    Objects.requireNonNull(request, "request");

    UUID processInstanceId = request.processInstanceId();
    String variableName = request.variableName();
    Long scopeKey = request.scopeElementInstanceKey();
    Map<String, Object> value = request.value() == null ? Map.of() : request.value();

    if (variableName == null || variableName.isBlank()) {
      LOG.warn(
          "Skip VARIABLE sync for blank variableName processInstanceId={} scopeKey={}",
          processInstanceId,
          scopeKey);
      return null;
    }

    ProcessInstanceVariableEntity existing =
        variables
            .findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(
                processInstanceId, variableName, scopeKey)
            .orElse(null);

    if (existing != null
        && request.position() > 0L
        && existing.getPosition() >= request.position()) {
      LOG.debug(
          "Skip stale variable processInstanceId={} name={} existingPos={} incomingPos={}",
          processInstanceId,
          variableName,
          existing.getPosition(),
          request.position());
      return ProcessInstanceMapper.toVariableResponse(existing);
    }

    Instant occurredAt = request.occurredAt() == null ? Instant.now() : request.occurredAt();

    boolean created = existing == null;

    ProcessInstanceVariableEntity entity = created ? new ProcessInstanceVariableEntity() : existing;

    if (created) {
      entity.setId(UUID.randomUUID());
    }
    entity.setProcessInstanceId(processInstanceId);
    entity.setVariableName(variableName);
    entity.setScopeElementInstanceKey(scopeKey);
    entity.applyValue(value, occurredAt, request.position());

    ProcessInstanceVariableEntity saved = variables.save(entity);

    LOG.debug(
        "Synced VARIABLE processInstanceId={} name={} created={} position={}",
        processInstanceId,
        variableName,
        created,
        request.position());

    return ProcessInstanceMapper.toVariableResponse(saved);
  }
}
