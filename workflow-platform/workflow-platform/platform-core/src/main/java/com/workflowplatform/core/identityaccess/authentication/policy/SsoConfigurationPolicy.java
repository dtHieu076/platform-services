package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class SsoConfigurationPolicy {

  public void validate(boolean testSucceeded, boolean confirmed) {
    if (!testSucceeded) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_TEST_REQUIRED");
    }
    if (!confirmed) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_CONFIRMATION_REQUIRED");
    }
  }
}
