package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="password_reset_tokens") public class PasswordResetTokenJpaEntity { @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id; private java.util.UUID userId; private String tokenHash; private java.time.Instant expiresAt; public UUID getId(){return id;} public void setId(UUID id){this.id=id;} public java.util.UUID getUserId(){return userId;} public void setUserId(java.util.UUID userId){this.userId=userId;} public String getTokenHash(){return tokenHash;} public void setTokenHash(String tokenHash){this.tokenHash=tokenHash;} public java.time.Instant getExpiresAt(){return expiresAt;} public void setExpiresAt(java.time.Instant expiresAt){this.expiresAt=expiresAt;} }
