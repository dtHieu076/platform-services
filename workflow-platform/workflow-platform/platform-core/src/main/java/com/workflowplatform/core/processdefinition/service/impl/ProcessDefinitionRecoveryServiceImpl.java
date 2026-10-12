package com.workflowplatform.core.processdefinition.service.impl;

import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionDeploymentPort;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionRecoveryService;
import com.workflowplatform.core.shared.port.WorkflowEngineReconnectPort;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessDefinitionRecoveryServiceImpl implements ProcessDefinitionRecoveryService {

  private static final String DEFAULT_RESOURCE_NAME = "process.bpmn";

  private final ProcessDefinitionVersionRepository versionRepository;
  private final ProcessDefinitionDeploymentPort deploymentPort;
  private final WorkflowEngineReconnectPort reconnectPort;

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean redeployLatest(UUID processDefinitionId, int versionNumber) {
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");

    Optional<ProcessDefinitionVersionEntity> maybeVersion =
        versionRepository.findByProcessDefinitionIdAndVersionNumber(
            processDefinitionId, versionNumber);

    if (maybeVersion.isEmpty()) {
      log.warn(
          "process_definition_recovery_skipped reason=version_not_found"
              + " processDefinitionId={} versionNumber={}",
          processDefinitionId,
          versionNumber);
      return false;
    }

    ProcessDefinitionVersionEntity version = maybeVersion.get();

    log.warn(
        "process_definition_recovery_started processDefinitionId={} versionNumber={}"
            + " bpmnHash={}",
        processDefinitionId,
        versionNumber,
        version.getBpmnHash());

    long startedAtNanos = System.nanoTime();
    try {
      var result = deploymentPort.deploy(version.getBpmnContent(), DEFAULT_RESOURCE_NAME);

      version.setZeebeDeploymentKey(result.workflowDeploymentKey());
      version.setZeebeProcessDefinitionKey(result.workflowProcessDefinitionKey());
      versionRepository.save(version);

      try {
        reconnectPort.forceReconnectAll("process_definition_redeployed");
      } catch (RuntimeException ex) {
        log.warn("stream_force_reconnect_failed error={}", ex.getMessage());
      }

      log.info(
          "process_definition_recovery_completed processDefinitionId={} versionNumber={}"
              + " newDeploymentKey={} newProcessDefinitionKey={} elapsedMs={}",
          processDefinitionId,
          versionNumber,
          result.workflowDeploymentKey(),
          result.workflowProcessDefinitionKey(),
          (System.nanoTime() - startedAtNanos) / 1_000_000L);

      return true;
    } catch (RuntimeException ex) {
      log.error(
          "process_definition_recovery_failed processDefinitionId={} versionNumber={}"
              + " errorType={} errorMessage={}",
          processDefinitionId,
          versionNumber,
          ex.getClass().getName(),
          ex.getMessage(),
          ex);
      throw ex;
    }
  }
}
