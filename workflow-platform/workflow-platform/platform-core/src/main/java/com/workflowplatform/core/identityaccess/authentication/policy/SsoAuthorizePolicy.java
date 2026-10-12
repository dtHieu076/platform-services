package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class SsoAuthorizePolicy {

  public void validateEnabled(boolean enabled) {
    if (!enabled) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_DISABLED");
    }
  }
}
