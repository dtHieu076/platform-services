package com.workflowplatform.core.identityaccess.organization.service;

import java.util.UUID;

public interface OrganizationProvisioningService {

  ProvisionedOrganization provisionPersonalOrganization(
      UUID userId, String email, String displayName);

  record ProvisionedOrganization(
      UUID organizationId, UUID environmentId) {}
}