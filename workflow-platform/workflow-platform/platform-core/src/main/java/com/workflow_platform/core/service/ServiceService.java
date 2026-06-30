package com.workflow_platform.core.service;

import com.workflow_platform.core.service.dto.*;
import java.util.List;
import java.util.UUID;

public interface ServiceService {
    ServiceResponse registerService(RegisterServiceRequest request);
    CredentialResponse issueCredentials(UUID id, IssueCredentialRequest request);
    Object updateTopicPermissions(UUID id, UpdateTopicPermissionsRequest request);
    List<ServiceResponse> listServices(String status, String connectionStatus, String search);
    ServiceDetailsResponse getServiceDetails(UUID id);
    ServiceResponse updateServiceConfig(UUID id, UpdateServiceConfigRequest request);
    ServiceHealthCheckResponse healthCheck(UUID id);
}