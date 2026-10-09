package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceVariableRecordCommand;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceVariableRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceVariableRepositoryPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceVariableView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import com.workflowplatform.core.processinstance.domain.valueobject.ElementInstanceKey;
import com.workflowplatform.core.processinstance.domain.valueobject.ProcessInstanceId;
import com.workflowplatform.core.processinstance.domain.valueobject.ProcessInstanceVariableName;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SyncProcessInstanceVariableRecordHandler
    implements SyncProcessInstanceVariableRecordUseCase {

  private static final Logger LOG =
      LoggerFactory.getLogger(SyncProcessInstanceVariableRecordHandler.class);

  private final ProcessInstanceVariableRepositoryPort variables;

  @Override
  public ProcessInstanceVariableView execute(SyncProcessInstanceVariableRecordCommand input) {

    Objects.requireNonNull(input, "input");

    long startedAtNanos = System.nanoTime();

    String variableName = input.variableName();
    UUID processInstanceId = input.processInstanceId();
    Long scopeKey = input.scopeElementInstanceKey();
    Map<String, Object> value = input.value() == null ? Map.of() : input.value();

    LOG.debug(
        "variable_sync_started"
            + " processInstanceId={}"
            + " variableName={} scopeKey={}"
            + " incomingPosition={}"
            + " occurredAt={} valueEntryCount={}"
            + " valueKeys={}",
        processInstanceId,
        variableName,
        scopeKey,
        input.position(),
        input.occurredAt(),
        value.size(),
        valueKeys(value));

    if (variableName == null || variableName.isBlank()) {

      LOG.warn(
          "variable_sync_skipped"
              + " reason=blank_variable_name"
              + " processInstanceId={}"
              + " scopeKey={} incomingPosition={}"
              + " elapsedMs={}",
          processInstanceId,
          scopeKey,
          input.position(),
          elapsedMillis(startedAtNanos));

      return null;
    }

    ProcessInstanceVariable existing =
        variables.findByNameAndScope(processInstanceId, variableName, scopeKey).orElse(null);

    if (existing != null && input.position() > 0L && existing.position() >= input.position()) {

      LOG.info(
          "variable_sync_skipped"
              + " reason=stale_record"
              + " processInstanceId={}"
              + " variableName={} scopeKey={}"
              + " existingPosition={}"
              + " incomingPosition={}"
              + " existingUpdatedAt={}"
              + " elapsedMs={}",
          processInstanceId,
          variableName,
          scopeKey,
          existing.position(),
          input.position(),
          existing.updatedAt(),
          elapsedMillis(startedAtNanos));

      return toView(existing);
    }

    boolean created = existing == null;

    Instant occurredAt = input.occurredAt() == null ? Instant.now() : input.occurredAt();

    ProcessInstanceVariable next =
        new ProcessInstanceVariable(
            created ? UUID.randomUUID() : existing.id(),
            ProcessInstanceId.of(processInstanceId),
            ProcessInstanceVariableName.of(variableName),
            scopeKey == null ? null : ElementInstanceKey.of(scopeKey),
            value,
            occurredAt,
            input.position());

    try {
      ProcessInstanceVariable saved = variables.save(next);

      LOG.info(
          "variable_sync_saved"
              + " processInstanceId={}"
              + " variableId={} variableName={}"
              + " scopeKey={} created={}"
              + " previousPosition={}"
              + " currentPosition={}"
              + " occurredAt={} valueEntryCount={}"
              + " valueKeys={} elapsedMs={}",
          processInstanceId,
          saved.id(),
          saved.name().value(),
          saved.scopeElementInstanceKey() == null ? null : saved.scopeElementInstanceKey().value(),
          created,
          existing == null ? null : existing.position(),
          saved.position(),
          saved.updatedAt(),
          value.size(),
          valueKeys(value),
          elapsedMillis(startedAtNanos));

      return toView(saved);
    } catch (RuntimeException exception) {
      LOG.error(
          "variable_sync_failed"
              + " processInstanceId={}"
              + " variableName={} scopeKey={}"
              + " incomingPosition={}"
              + " created={} valueEntryCount={}"
              + " valueKeys={} elapsedMs={}"
              + " errorType={} errorMessage={}",
          processInstanceId,
          variableName,
          scopeKey,
          input.position(),
          created,
          value.size(),
          valueKeys(value),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  private ProcessInstanceVariableView toView(ProcessInstanceVariable variable) {

    return new ProcessInstanceVariableView(
        variable.name().value(),
        variable.value(),
        variable.scopeElementInstanceKey() == null
            ? null
            : variable.scopeElementInstanceKey().value(),
        variable.updatedAt());
  }

  private static Set<String> valueKeys(Map<String, Object> value) {

    if (value == null || value.isEmpty()) {
      return Set.of();
    }

    return new TreeSet<>(value.keySet());
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
