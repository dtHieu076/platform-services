package com.workflowplatform.core.integration.domain.policy;

import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public final class ServiceCredentialPolicy {
  public void validateExpiry(Instant expiresAt, Instant now) {
    if (expiresAt != null && !expiresAt.isAfter(now)) {
      throw new IllegalArgumentException("credential expiry must be in the future");
    }
  }

  public void validateExpiresInDays(Integer expiresInDays, int maxDays) {
    if (expiresInDays == null) {
      return;
    }
    if (expiresInDays <= 0) {
      throw new IllegalArgumentException("expiresInDays must be a positive integer");
    }
    if (expiresInDays > maxDays) {
      throw new IllegalArgumentException("expiresInDays must not exceed " + maxDays + " days");
    }
  }
}
