package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class SsoCallbackPolicy {

  public void validateState(boolean stateExists, boolean stateExpired) {
    if (!stateExists) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_STATE_NOT_FOUND");
    }
    if (stateExpired) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_STATE_EXPIRED");
    }
  }
}
