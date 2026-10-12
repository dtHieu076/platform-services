package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.dto.response.AuthenticatedServiceResponse;
import com.workflowplatform.core.integration.dto.response.CredentialCreatedResponse;
import com.workflowplatform.core.integration.dto.response.ServiceCredentialResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceCredentialService {

  CredentialCreatedResponse generate(
      UUID environmentId, UUID serviceId, GenerateServiceCredentialRequest request, UUID actorId);

  List<ServiceCredentialResponse> list(UUID environmentId, UUID serviceId);

  /**
   * Cross-module: xác thực API key cho Worker SDK handshake. Trả về empty nếu key không hợp lệ /
   * service không khả dụng.
   */
  Optional<AuthenticatedServiceResponse> authenticate(String rawApiKey);
}
