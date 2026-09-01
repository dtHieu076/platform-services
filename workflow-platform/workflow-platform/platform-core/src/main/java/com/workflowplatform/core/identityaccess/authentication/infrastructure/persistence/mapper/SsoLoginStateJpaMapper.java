package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoLoginState;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.*;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.SsoLoginStateJpaEntity;

public final class SsoLoginStateJpaMapper {
    public SsoLoginState toDomain(SsoLoginStateJpaEntity e) { return new SsoLoginState(e.getId(), OidcState.of(e.getState()), PkceVerifier.of(e.getPkceVerifier()), PkceChallenge.of(e.getPkceChallenge()), RedirectUri.of(e.getRedirectUri()), e.getExpiresAt(), e.getCreatedAt()); }
    public SsoLoginStateJpaEntity toEntity(SsoLoginState d) { var e=new SsoLoginStateJpaEntity(); e.setId(d.id()); e.setState(d.state().value()); e.setPkceVerifier(d.verifier().value()); e.setPkceChallenge(d.challenge().value()); e.setRedirectUri(d.redirectUri().value()); e.setExpiresAt(d.expiresAt()); e.setCreatedAt(d.createdAt()); return e; }
}
