package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import com.workflowplatform.core.auditlog.repository.AuditLogRepository;
import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionAuditPort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessDefinitionAuditAdapter implements ProcessDefinitionAuditPort {

  private final AuditLogRepository auditLogRepository;
  private final ClockPort clock;

  @Override
  public void deployed(UUID actorId, UUID processDefinitionId, int versionNumber) {
    write(actorId, processDefinitionId, "process.deploy", "version=" + versionNumber);
  }

  @Override
  public void suspended(UUID actorId, UUID processDefinitionId, String reason) {
    write(actorId, processDefinitionId, "process.suspend", reason);
  }

  @Override
  public void activated(UUID actorId, UUID processDefinitionId, String reason) {
    write(actorId, processDefinitionId, "process.activate", reason);
  }

  @Override
  public void archived(UUID actorId, UUID processDefinitionId, String reason) {
    write(actorId, processDefinitionId, "process.archive", reason);
  }

  @Override
  public void unarchived(UUID actorId, UUID processDefinitionId, String reason) {
    write(actorId, processDefinitionId, "process.unarchive", reason);
  }

  @Override
  public void ownerChanged(UUID actorId, UUID processDefinitionId, UUID ownerTeamId) {
    write(actorId, processDefinitionId, "process.owner_change", "teamId=" + ownerTeamId);
  }

  @Override
  public void metadataUpdated(UUID actorId, UUID processDefinitionId) {
    write(actorId, processDefinitionId, "process.metadata_update", "metadata updated");
  }

  @Override
  public void migrationRequested(UUID actorId, UUID processDefinitionId, int targetVersion) {
    write(actorId, processDefinitionId, "process.migrate", "targetVersion=" + targetVersion);
  }

  @Override
  public void validated(UUID actorId, String bpmnProcessId, boolean valid) {
    if (bpmnProcessId == null) return;
    try {
      AuditLogEntity log = new AuditLogEntity();
      log.setId(UUID.randomUUID());
      log.setActorType("USER");
      log.setActorUserId(actorId);
      log.setAction("process.validate");
      log.setResourceType("BPMN_PROCESS");
      log.setResourceId(bpmnProcessId);
      log.setResourceName(bpmnProcessId);
      log.setReason("valid=" + valid);
      log.setCreatedAt(clock.now());
      auditLogRepository.save(log);
    } catch (RuntimeException ex) {
      log.warn("audit_write_failed action=process.validate error={}", ex.getMessage());
    }
  }

  private void write(UUID actorId, UUID processDefinitionId, String action, String reason) {
    if (processDefinitionId == null) return;
    try {
      AuditLogEntity log = new AuditLogEntity();
      log.setId(UUID.randomUUID());
      log.setActorType("USER");
      log.setActorUserId(actorId);
      log.setAction(action);
      log.setResourceType("PROCESS_DEFINITION");
      log.setResourceId(processDefinitionId.toString());
      log.setReason(reason);
      log.setCreatedAt(clock.now());
      auditLogRepository.save(log);
    } catch (RuntimeException ex) {
      // Audit fail không được rollback business action — chỉ log và bỏ qua
      log.warn(
          "audit_write_failed action={} pdId={} error={}",
          action,
          processDefinitionId,
          ex.getMessage());
    }
  }
}
