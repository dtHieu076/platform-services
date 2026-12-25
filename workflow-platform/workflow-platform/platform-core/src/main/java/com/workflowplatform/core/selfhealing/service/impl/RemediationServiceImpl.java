package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.agents.incident.action.RemediationOrchestrator;
import com.workflowplatform.core.selfhealing.api.dto.RemediationContracts.ExecuteRemediationRequest;
import com.workflowplatform.core.selfhealing.api.dto.RemediationContracts.RemediationRunResponse;
import com.workflowplatform.core.selfhealing.api.dto.mapper.RemediationRunMapper;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.RemediationRunEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.RemediationActionType;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.RemediationRunRepository;
import com.workflowplatform.core.selfhealing.service.RemediationService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RemediationServiceImpl implements RemediationService {

  private final RemediationRunRepository runs;
  private final FailureRepository failures;
  private final RemediationOrchestrator orchestrator;
  private final ClockPort clock;

  @Override
  @Transactional(readOnly = true)
  public List<RemediationRunResponse> listByFailure(UUID environmentId, UUID failureId) {
    boolean exists =
        failures
            .findById(failureId)
            .filter(f -> Objects.equals(f.getEnvironmentId(), environmentId))
            .isPresent();
    if (!exists) {
      throw BusinessException.of(ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found");
    }
    return runs.findByFailureIdOrderByCreatedAtDesc(failureId).stream()
        .map(RemediationRunMapper::toResponse)
        .toList();
  }

  @Override
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  public RemediationRunResponse approve(UUID environmentId, UUID runId, UUID actorId) {
    RemediationRunEntity run = loadRunOrThrow(environmentId, runId);
    return RemediationRunMapper.toResponse(orchestrator.approveAndExecute(run.getId(), actorId));
  }

  @Override
  public RemediationRunResponse reject(
      UUID environmentId, UUID runId, UUID actorId, String reason) {
    RemediationRunEntity run = loadRunOrThrow(environmentId, runId);
    return RemediationRunMapper.toResponse(orchestrator.rejectRun(run.getId(), actorId, reason));
  }

  @Override
  public RemediationRunResponse executeManual(
      UUID environmentId, UUID failureId, ExecuteRemediationRequest request, UUID actorId) {
    FailureEntity failure =
        failures
            .findById(failureId)
            .filter(f -> Objects.equals(f.getEnvironmentId(), environmentId))
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not found"));
    if (failure.getStatus().isTerminal()) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_INVALID_TRANSITION, "Failure already terminal");
    }

    RemediationActionType type;
    try {
      type = RemediationActionType.valueOf(request.actionType().toUpperCase());
    } catch (RuntimeException ex) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_ACTION_NOT_ALLOWED, "Unknown action: " + request.actionType());
    }
    Map<String, Object> params = request.params() == null ? Map.of() : request.params();
    Instant now = clock.now();

    String key = RemediationRunEntity.computeIdempotencyKey(failureId, type, params);
    RemediationRunEntity run =
        runs.save(
            RemediationRunEntity.create(
                failureId, type, params, "MANUAL", "manual-execution", key, now));
    return RemediationRunMapper.toResponse(orchestrator.approveAndExecute(run.getId(), actorId));
  }

  private RemediationRunEntity loadRunOrThrow(UUID environmentId, UUID runId) {
    RemediationRunEntity run =
        runs.findById(runId)
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Remediation run not found"));
    // Validate scope through failure
    failures
        .findById(run.getFailureId())
        .filter(f -> Objects.equals(f.getEnvironmentId(), environmentId))
        .orElseThrow(() ->
            BusinessException.of(
                ErrorCode.SELF_HEALING_FAILURE_NOT_FOUND, "Failure not in environment"));
    return run;
  }
}
