package com.workflowplatform.core.identityaccess.authentication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sso_login_states")
@Getter
@Setter
@NoArgsConstructor
public class SsoLoginStateEntity {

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

    public static SsoLoginStateEntity create(
            String state,
            String pkceVerifier,
            String pkceChallenge,
            String redirectUri,
            Instant expiresAt,
            Instant now) {
        SsoLoginStateEntity entity = new SsoLoginStateEntity();
        entity.setId(UUID.randomUUID());
        entity.setState(state);
        entity.setPkceVerifier(pkceVerifier);
        entity.setPkceChallenge(pkceChallenge);
        entity.setRedirectUri(redirectUri);
        entity.setExpiresAt(expiresAt);
        entity.setCreatedAt(now);
        return entity;
    }

    public boolean isExpiredAt(Instant now) {
        return !expiresAt.isAfter(now);
    }
}