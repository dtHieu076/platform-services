package com.workflowplatform.core.identityaccess.authentication.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sso_configurations")
@Getter
@Setter
@NoArgsConstructor
public class SsoConfigurationEntity {

  public static final String PROVIDER_OIDC = "oidc";

  @Id private UUID id;

  @Column(name = "provider", nullable = false, length = 50)
  private String provider;

  @Column(name = "issuer_url", nullable = false, length = 2048)
  private String issuerUrl;

  @Column(name = "client_id", nullable = false, length = 255)
  private String clientId;

  @Column(name = "client_secret", nullable = false, columnDefinition = "TEXT")
  private String clientSecret;

  @Column(name = "redirect_uri", nullable = false, length = 2048)
  private String redirectUri;

  @Column(name = "enabled", nullable = false)
  private boolean enabled;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static SsoConfigurationEntity create(
      String provider,
      String issuerUrl,
      String clientId,
      String clientSecret,
      String redirectUri,
      boolean enabled,
      Instant now) {

    Objects.requireNonNull(now, "now");

    SsoConfigurationEntity entity = new SsoConfigurationEntity();
    entity.setId(UUID.randomUUID());
    entity.setProvider(normalizeProvider(provider));
    entity.setIssuerUrl(validateIssuerUrl(issuerUrl));
    entity.setClientId(requireNonBlank(clientId, "clientId"));
    entity.setClientSecret(requireNonBlank(clientSecret, "clientSecret"));
    entity.setRedirectUri(requireNonBlank(redirectUri, "redirectUri"));
    entity.setEnabled(enabled);
    entity.setUpdatedAt(now);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void update(
      String issuerUrl,
      String clientId,
      String clientSecret,
      String redirectUri,
      boolean enabled,
      Instant now) {
    this.issuerUrl = validateIssuerUrl(issuerUrl);
    this.clientId = requireNonBlank(clientId, "clientId");
    this.clientSecret = requireNonBlank(clientSecret, "clientSecret");
    this.redirectUri = requireNonBlank(redirectUri, "redirectUri");
    this.enabled = enabled;
    this.updatedAt = now;
  }

  public void disable(Instant now) {
    this.enabled = false;
    this.updatedAt = now;
  }

  // ============================================================
  // VALIDATION
  // ============================================================

  private static String normalizeProvider(String value) {
    if (value == null || value.isBlank()) {
      return PROVIDER_OIDC;
    }
    return value.trim().toLowerCase(Locale.ROOT);
  }

  private static String validateIssuerUrl(String value) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ISSUER_URL_REQUIRED");
    }
    String normalized = value.trim();
    if (!normalized.startsWith("https://")) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "issuerUrl must start with https://");
    }
    return normalized;
  }

  private static String requireNonBlank(String value, String field) {
    if (value == null || value.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, field + "_REQUIRED");
    }
    return value.trim();
  }
}
