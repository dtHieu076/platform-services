package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.AgentContracts;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts.AgentSessionResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AgentSessionService {
  List<AgentSessionResponse> list(UUID envId, UUID failureId);

  List<AgentSessionResponse> listPending(UUID envId);

  AgentSessionResponse detail(UUID envId, UUID sessionId);

  AgentSessionResponse investigate(UUID envId, UUID failureId, UUID actorId);

  void cancel(UUID envId, UUID sessionId, String reason);

  AgentSessionResponse answer(UUID envId, UUID sessionId, String answer, UUID actorId);

  AgentContracts.AgentRoiOverviewResponse getRoi(UUID envId, Instant from, Instant to);

  AgentContracts.AgentReportResponse getReport(UUID envId, UUID sessionId);

  List<ConfigContracts.AuditExportRow> auditExport(UUID envId, Instant from, Instant to);

  AgentSessionResponse resume(UUID envId, UUID sessionId, UUID actorId);
}
