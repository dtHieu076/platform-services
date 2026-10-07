package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.SyncProcessInstanceRecordCommand;
import com.workflowplatform.core.processinstance.application.port.in.SyncProcessInstanceRecordUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceRepositoryPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.domain.valueobject.ProcessInstanceStatus;
import java.time.Instant;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Đồng bộ lifecycle (status / endTime) của process instance. Trả về null nếu instance chưa có trong
 * shadow DB (bỏ qua record).
 */
public final class SyncProcessInstanceRecordHandler implements SyncProcessInstanceRecordUseCase {

  private static final Logger LOG = LoggerFactory.getLogger(SyncProcessInstanceRecordHandler.class);

  private final ProcessInstanceRepositoryPort instances;

  public SyncProcessInstanceRecordHandler(ProcessInstanceRepositoryPort instances) {
    this.instances = Objects.requireNonNull(instances, "instances");
  }

  @Override
  public ProcessInstanceView execute(SyncProcessInstanceRecordCommand input) {
    Objects.requireNonNull(input, "input");

    ProcessInstance current =
        instances.findByZeebeProcessInstanceKey(input.zeebeProcessInstanceKey()).orElse(null);

    if (current == null) {
      LOG.warn(
          "Skip PROCESS sync for unknown zeebeKey={} intent={} position={} — "
              + "instance not yet persisted by Core",
          input.zeebeProcessInstanceKey(),
          input.lifecycleState(),
          input.position());
      return null;
    }

    Instant at = input.occurredAt() == null ? Instant.now() : input.occurredAt();
    ProcessInstance next = applyLifecycle(current, input.lifecycleState(), at);

    if (next == current) {
      return toView(current);
    }

    ProcessInstance saved = instances.save(next);
    LOG.debug(
        "Synced PROCESS zeebeKey={} -> status={}",
        input.zeebeProcessInstanceKey(),
        saved.status().name());
    return toView(saved);
  }

  private ProcessInstance applyLifecycle(ProcessInstance current, String lifecycle, Instant at) {
    if (lifecycle == null) return current;
    return switch (lifecycle) {
      case "ELEMENT_COMPLETED" ->
          current.status() == ProcessInstanceStatus.COMPLETED ? current : current.complete(at);
      case "ELEMENT_TERMINATED" ->
          current.status() == ProcessInstanceStatus.TERMINATED
              ? current
              : current.terminate("Terminated in Zeebe", at);
      default -> current;
    };
  }

  private ProcessInstanceView toView(ProcessInstance i) {
    return new ProcessInstanceView(
        i.id().value(),
        i.zeebeProcessInstanceKey().value(),
        i.processDefinitionId().value(),
        i.processKey().value(),
        i.processDefinitionVersion().value(),
        i.businessKey() == null ? null : i.businessKey().value(),
        i.status().name().toLowerCase(),
        i.startedByType().name().toLowerCase(),
        i.startTime(),
        i.endTime());
  }
}
