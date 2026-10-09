package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceElementRecordCommand;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceElementRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceElementRepositoryPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceElementView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import java.time.Instant;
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
public class SyncProcessInstanceElementRecordHandler
    implements SyncProcessInstanceElementRecordUseCase {

  private static final Logger LOG =
      LoggerFactory.getLogger(SyncProcessInstanceElementRecordHandler.class);

  private final ProcessInstanceElementRepositoryPort elements;

  @Override
  public ProcessInstanceElementView execute(SyncProcessInstanceElementRecordCommand input) {
    Objects.requireNonNull(input, "input");

    Long key = input.elementInstanceKey();
    if (key == null || key <= 0) return null;

    String state = normalizeState(input.lifecycleState());
    ProcessInstanceElement existing = elements.findByElementInstanceKey(key).orElse(null);

    if (existing != null && input.position() > 0 && existing.position() >= input.position()) {
      LOG.trace(
          "Skip stale element key={} existingPos={} incomingPos={}",
          key,
          existing.position(),
          input.position());
      return toView(existing);
    }

    Instant at = input.occurredAt() == null ? Instant.now() : input.occurredAt();
    Instant activatedAt = existing == null ? null : existing.activatedAt();
    Instant completedAt = existing == null ? null : existing.completedAt();

    switch (state) {
      case "active" -> activatedAt = activatedAt == null ? at : activatedAt;
      case "completed", "terminated" -> {
        activatedAt = activatedAt == null ? at : activatedAt;
        completedAt = at;
      }
      default -> {
        /* giữ nguyên */
      }
    }

    ProcessInstanceElement next =
        new ProcessInstanceElement(
            existing == null ? UUID.randomUUID() : existing.id(),
            com.workflowplatform.core.processinstance.domain.valueobject.ProcessInstanceId.of(
                input.processInstanceId()),
            com.workflowplatform.core.processinstance.domain.valueobject.ElementInstanceKey.of(key),
            com.workflowplatform.core.processinstance.domain.valueobject.ElementId.of(
                input.elementId()),
            com.workflowplatform.core.processinstance.domain.valueobject.ElementName.of(
                input.elementName()),
            com.workflowplatform.core.processinstance.domain.valueobject.ElementType.of(
                input.elementType()),
            state,
            activatedAt,
            completedAt,
            input.position());

    return toView(elements.save(next));
  }

  private String normalizeState(String lifecycle) {
    if (lifecycle == null) return "active";
    return switch (lifecycle) {
      case "ELEMENT_ACTIVATING", "ELEMENT_ACTIVATED" -> "active";
      case "ELEMENT_COMPLETING", "ELEMENT_COMPLETED" -> "completed";
      case "ELEMENT_TERMINATING", "ELEMENT_TERMINATED" -> "terminated";
      default -> "active";
    };
  }

  private ProcessInstanceElementView toView(ProcessInstanceElement e) {
    return new ProcessInstanceElementView(
        e.elementInstanceKey().value(),
        e.elementId().value(),
        e.elementName() == null ? null : e.elementName().value(),
        e.elementType() == null ? null : e.elementType().value(),
        e.state(),
        e.activatedAt(),
        e.completedAt());
  }
}
