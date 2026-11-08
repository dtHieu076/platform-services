package com.workflowplatform.core.identityaccess.authentication.integration;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthenticationOrganizationPort {

    Optional<UUID> findFirstActiveOrganizationId(UUID userId);

    boolean isActiveMember(UUID userId, UUID organizationId);

    List<OrganizationSummary> listActiveOrganizations(UUID userId);

    record OrganizationSummary(UUID id, String name, String slug, String role) {
    }
}