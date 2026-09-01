package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.domain.model.ServiceCredential;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceCredentialRepositoryPort {

    ServiceCredential save(ServiceCredential credential);

    List<ServiceCredential> findByServiceId(UUID serviceId);

    Optional<ServiceCredential> findByApiKeyPrefix(
            String apiKeyPrefix
    );

    void revokeActiveByServiceId(
            UUID serviceId,
            UUID revokedBy
    );
}