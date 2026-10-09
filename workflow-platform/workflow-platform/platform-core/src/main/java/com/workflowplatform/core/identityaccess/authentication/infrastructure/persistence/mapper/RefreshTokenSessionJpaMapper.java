package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.authentication.domain.model.RefreshTokenSession;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.RefreshTokenSessionJpaEntity;

public final class RefreshTokenSessionJpaMapper {
  public RefreshTokenSession toDomain(RefreshTokenSessionJpaEntity e) {
    return new RefreshTokenSession(
        e.getId(),
        e.getUserId(),
        e.getTokenHash(),
        e.getFamilyId(),
        e.getParentTokenId(),
        e.getReplacedByTokenId(),
        e.getIssuedAt(),
        e.getExpiresAt(),
        e.getAbsoluteExpiresAt(),
        e.getRotatedAt(),
        e.getRevokedAt(),
        e.getRevocationReason(),
        e.getCreatedIp(),
        e.getUserAgent());
  }

  public RefreshTokenSessionJpaEntity toEntity(RefreshTokenSession d) {
    var e = new RefreshTokenSessionJpaEntity();
    e.setId(d.id());
    e.setUserId(d.userId());
    e.setTokenHash(d.tokenHash());
    e.setFamilyId(d.familyId());
    e.setParentTokenId(d.parentTokenId());
    e.setReplacedByTokenId(d.replacedByTokenId());
    e.setIssuedAt(d.issuedAt());
    e.setExpiresAt(d.expiresAt());
    e.setAbsoluteExpiresAt(d.absoluteExpiresAt());
    e.setRotatedAt(d.rotatedAt());
    e.setRevokedAt(d.revokedAt());
    e.setRevocationReason(d.revocationReason());
    e.setCreatedIp(d.createdIp());
    e.setUserAgent(d.userAgent());
    return e;
  }
}
