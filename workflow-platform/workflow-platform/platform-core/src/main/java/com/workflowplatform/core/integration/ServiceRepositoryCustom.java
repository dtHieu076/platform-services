package com.workflowplatform.core.integration;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.workflowplatform.core.integration.dto.ServiceLookupResponse;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Custom fragment for ServiceRepository. */
public interface ServiceRepositoryCustom {

    /**
     * UC-36: search services with optional status/owner-team filters, scoped to the
     * caller's teams.
     */
    Page<ServiceEntity> searchServices(UUID environmentId, String status, UUID ownerTeamId, Set<UUID> scopeTeamIds,
            Pageable pageable);

    List<ServiceLookupResponse> lookupActiveServices(UUID environmentId, Set<UUID> scopeTeamIds, int limit);
}
