package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class LocalLoginPolicy {

  public static final String GENERIC_AUTHENTICATION_ERROR =
      "Email hoặc mật khẩu không chính xác";

  public void validateCredentialResult(boolean passwordMatches) {
    if (!passwordMatches) {
      throw BusinessException.of(
          ErrorCode.UNAUTHENTICATED, GENERIC_AUTHENTICATION_ERROR);
    }
  }
}
