package com.yourplatform.core.integration;

import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.integration.dto.CredentialResponse;
import com.yourplatform.core.integration.dto.HealthCheckResponse;
import com.yourplatform.core.integration.dto.IssueCredentialRequest;
import com.yourplatform.core.integration.dto.RegisterServiceRequest;
import com.yourplatform.core.integration.dto.ServiceDetailResponse;
import com.yourplatform.core.integration.dto.ServiceResponse;
import com.yourplatform.core.integration.dto.UpdateServiceRequest;
import com.yourplatform.core.integration.dto.UpdateTopicPermissionsRequest;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Service contract for Satellite Service (Integration) use cases (UC-33 -> UC-40).
 * Implementation manages service lifecycle, credential issuance/revocation and
 * topic permission grants, fully independent of the Zeebe engine.
 */
public interface IntegrationService {

    // UC-33: register a new satellite service (starts in 'inactive' status)
    ServiceResponse register(String environment, RegisterServiceRequest request);

    // UC-34: issue a new credential for a service, optionally revoking the existing one
    CredentialResponse issueCredential(String environment, UUID serviceId, IssueCredentialRequest request);

    // UC-35: replace the full set of topics a service is permitted to process
    Map<String, Object> updateTopicPermissions(String environment, UUID serviceId, UpdateTopicPermissionsRequest request);

    // UC-36: list services and their connection status
    PageResponse<ServiceResponse> list(String environment, Integer page, Integer pageSize, String status, UUID ownerTeamId);

    // UC-37: get service detail with processing statistics for a time range
    ServiceDetailResponse getById(String environment, UUID id, OffsetDateTime statsFrom, OffsetDateTime statsTo);

    // UC-38 / UC-40: update communication mode, Kafka topics and rate/throughput limits
    ServiceResponse update(String environment, UUID id, UpdateServiceRequest request);

    // UC-39: actively check the communication channel to a service (heartbeat check or Kafka probe)
    HealthCheckResponse healthCheck(String environment, UUID id);
}
