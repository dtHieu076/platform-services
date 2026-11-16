package com.workflowplatform.core.identityaccess.organization.service;

import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.CreateOrganizationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.OrganizationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.OrganizationDtos.UpdateOrganizationRequest;
import java.util.UUID;

public interface OrganizationCommandService {

  OrganizationResponse create(UUID actorUserId, CreateOrganizationRequest request);

  OrganizationResponse update(
      UUID actorUserId, UUID organizationId, UpdateOrganizationRequest request);

  void delete(UUID actorUserId, UUID organizationId);

  void setDefault(UUID actorUserId, UUID organizationId);
}
