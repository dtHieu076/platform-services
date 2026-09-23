package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name="refresh_token_sessions") @Getter @Setter
public class RefreshTokenSessionJpaEntity {
    @Id private UUID id;
    @Column(name="user_id",nullable=false) private UUID userId;
    @Column(name="token_hash",nullable=false,unique=true,length=64) private String tokenHash;
    @Column(name="family_id",nullable=false) private UUID familyId;
    @Column(name="parent_token_id") private UUID parentTokenId;
    @Column(name="replaced_by_token_id") private UUID replacedByTokenId;
    @Column(name="issued_at",nullable=false) private Instant issuedAt;
    @Column(name="expires_at",nullable=false) private Instant expiresAt;
    @Column(name="absolute_expires_at",nullable=false) private Instant absoluteExpiresAt;
    @Column(name="rotated_at") private Instant rotatedAt;
    @Column(name="revoked_at") private Instant revokedAt;
    @Column(name="revocation_reason",length=100) private String revocationReason;
    @Column(name="created_ip",length=64) private String createdIp;
    @Column(name="user_agent",length=512) private String userAgent;
}
