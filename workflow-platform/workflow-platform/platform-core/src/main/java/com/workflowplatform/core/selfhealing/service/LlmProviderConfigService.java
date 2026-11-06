package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.dto.request.CreateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.dto.request.TestLlmConnectionRequest;
import com.workflowplatform.core.selfhealing.dto.request.UpdateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.dto.response.LlmProviderConfigResponse;
import com.workflowplatform.core.selfhealing.dto.response.LlmTestConnectionResponse;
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
