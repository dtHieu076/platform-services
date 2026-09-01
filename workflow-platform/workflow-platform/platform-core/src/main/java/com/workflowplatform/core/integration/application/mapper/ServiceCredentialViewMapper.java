package com.workflowplatform.core.integration.application.mapper;

import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import com.workflowplatform.core.integration.domain.model.ServiceCredential;

public final class ServiceCredentialViewMapper {
    public ServiceCredentialView toView(ServiceCredential credential) {
        return new ServiceCredentialView(
                credential.id().value(),
                credential.serviceId(),
                credential.label(),
                credential.apiKeyPrefix().value(),
                credential.issuedAt(),
                credential.expiresAt(),
                credential.revokedAt(),
                credential.issuedBy());
    }
}
