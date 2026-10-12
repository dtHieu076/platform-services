package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class DisabledAccountPolicy {

  public void validateActive(boolean isDisabled) {
    if (isDisabled) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED,
          "Tài khoản đã bị vô hiệu hóa hoặc không còn tồn tại trên hệ thống");
    }
  }
}
