package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.CreateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.LlmProviderConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.LlmTestConnectionResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.TestLlmConnectionRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateLlmProviderConfigRequest;
import java.util.List;
import java.util.UUID;

public interface LlmProviderConfigService {

  List<LlmProviderConfigResponse> list(UUID environmentId);

  LlmProviderConfigResponse get(UUID environmentId, UUID id);

  LlmProviderConfigResponse create(
      UUID environmentId, CreateLlmProviderConfigRequest req, UUID actorId);

  LlmProviderConfigResponse update(
      UUID environmentId, UUID id, UpdateLlmProviderConfigRequest req, UUID actorId);

  void delete(UUID environmentId, UUID id, UUID actorId);

  LlmProviderConfigResponse activate(UUID environmentId, UUID id, UUID actorId);

  LlmTestConnectionResponse testConnection(UUID environmentId, TestLlmConnectionRequest req);
}
