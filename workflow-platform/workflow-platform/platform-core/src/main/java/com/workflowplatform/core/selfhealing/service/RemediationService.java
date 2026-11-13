package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.RemediationContracts.ExecuteRemediationRequest;
import com.workflowplatform.core.selfhealing.api.dto.RemediationContracts.RemediationRunResponse;
import java.util.List;
import java.util.UUID;

public interface RemediationService {

  List<RemediationRunResponse> listByFailure(UUID environmentId, UUID failureId);

  RemediationRunResponse approve(UUID environmentId, UUID runId, UUID actorId);

  RemediationRunResponse reject(UUID environmentId, UUID runId, UUID actorId, String reason);

  RemediationRunResponse executeManual(
      UUID environmentId, UUID failureId, ExecuteRemediationRequest request, UUID actorId);
}
