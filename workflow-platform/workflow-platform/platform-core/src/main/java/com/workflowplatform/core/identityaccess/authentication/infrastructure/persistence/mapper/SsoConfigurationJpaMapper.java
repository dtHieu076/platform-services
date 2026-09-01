package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoConfiguration;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.SsoConfigurationJpaEntity;
import java.util.UUID;

public final class SsoConfigurationJpaMapper {
    public SsoConfiguration toDomain(SsoConfigurationJpaEntity e) { return new SsoConfiguration(SsoProvider.from(e.getProvider()), IssuerUrl.of(e.getIssuerUrl()), ClientId.of(e.getClientId()), ClientSecret.of(e.getClientSecret()), RedirectUri.of(e.getRedirectUri()), e.isEnabled(), e.getUpdatedAt()); }
    public SsoConfigurationJpaEntity toEntity(SsoConfiguration d) { var e=new SsoConfigurationJpaEntity(); e.setId(UUID.randomUUID()); e.setProvider(d.provider().name().toLowerCase()); e.setIssuerUrl(d.issuerUrl().value()); e.setClientId(d.clientId().value()); e.setClientSecret(d.clientSecret().value()); e.setRedirectUri(d.redirectUri().value()); e.setEnabled(d.enabled()); e.setUpdatedAt(d.updatedAt()); return e; }
}
