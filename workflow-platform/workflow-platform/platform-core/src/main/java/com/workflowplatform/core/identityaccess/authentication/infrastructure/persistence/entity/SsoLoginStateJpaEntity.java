package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sso_login_states")
public class SsoLoginStateJpaEntity {

    @Id
    private UUID id;

    @Column(name = "state", nullable = false, unique = true, length = 255)
    private String state;

    @Column(name = "pkce_verifier", nullable = false, length = 255)
    private String pkceVerifier;

    @Column(name = "pkce_challenge", nullable = false, length = 255)
    private String pkceChallenge;

    @Column(name = "redirect_uri", nullable = false, length = 2048)
    private String redirectUri;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPkceVerifier() {
        return pkceVerifier;
    }

    public void setPkceVerifier(String pkceVerifier) {
        this.pkceVerifier = pkceVerifier;
    }

    public String getPkceChallenge() {
        return pkceChallenge;
    }

    public void setPkceChallenge(String pkceChallenge) {
        this.pkceChallenge = pkceChallenge;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}