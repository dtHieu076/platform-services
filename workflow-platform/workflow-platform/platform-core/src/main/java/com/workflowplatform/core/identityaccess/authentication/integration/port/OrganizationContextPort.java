package com.workflowplatform.core.identityaccess.authentication.integration.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationContextPort {

    Optional<UUID> findFirstActiveOrganizationId(UUID userId);

    boolean isActiveMember(UUID userId, UUID organizationId);

    List<OrganizationSummary> listActiveOrganizations(UUID userId);

    Optional<EnvironmentSummary> findDefaultForOrganization(UUID organizationId);

    record OrganizationSummary(UUID id, String name, String slug, String role) {
    }

    record EnvironmentSummary(UUID id, String name) {
    }
}