package com.workflowplatform.core.identityaccess.organization.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.mail")
public record OrganizationMailProperties(
    boolean enabled, String from, String fromName, String frontendBaseUrl, String logoUrl) {

  public OrganizationMailProperties {
    from = blank(from) ? "no-reply@nexura.local" : from.trim();
    fromName = blank(fromName) ? "Nexura" : fromName.trim();
    frontendBaseUrl = normalizeBaseUrl(frontendBaseUrl);
    logoUrl = blank(logoUrl) ? null : logoUrl.trim();
  }

  private static String normalizeBaseUrl(String value) {
    if (blank(value)) {
      return "http://localhost:4200";
    }
    String trimmed = value.trim();
    return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }
}
