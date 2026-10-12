package com.workflowplatform.core.identityaccess.authentication.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class BruteForceProtectionPolicy {

  public static final int MAX_CONSECUTIVE_FAILURES = 5;

  public boolean shouldBlock(int failureCount) {
    return failureCount >= MAX_CONSECUTIVE_FAILURES;
  }

  public void requireNotBlocked(boolean locked) {
    if (locked) {
      throw BusinessException.of(
          ErrorCode.TOO_MANY_REQUESTS,
          "Tài khoản tạm thời bị khóa do đăng nhập sai quá 5 lần liên tiếp. "
              + "Vui lòng thử lại sau 15 phút.");
    }
  }
}
