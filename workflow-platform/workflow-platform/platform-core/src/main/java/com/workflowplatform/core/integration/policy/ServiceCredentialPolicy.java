package com.workflowplatform.core.integration.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class ServiceCredentialPolicy {

  private static final int MAX_EXPIRES_IN_DAYS = 3650;

  /**
   * Validate expiresInDays cho API key credential. HTTP/application concern — không thuộc entity.
   */
  public void validateExpiresInDays(Integer expiresInDays) {
    if (expiresInDays == null) {
      return;
    }
    if (expiresInDays <= 0) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "expiresInDays must be a positive integer");
    }
    if (expiresInDays > MAX_EXPIRES_IN_DAYS) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "expiresInDays must not exceed " + MAX_EXPIRES_IN_DAYS + " days");
    }
  }
}
