package com.workflowplatform.core.integration.domain.policy;

import java.time.Instant;

public final class ServiceCredentialPolicy {
    public void validateExpiry(Instant expiresAt, Instant now) {
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new IllegalArgumentException("credential expiry must be in the future");
        }
    }

  /**
   * UC-SM-02 (US-034): expires_in_days là số nguyên dương; giá trị tối đa được cấu hình bởi policy
   * (mặc định 3650 ngày). null được phép — handler sẽ dùng giá trị mặc định 90 ngày.
   */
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
