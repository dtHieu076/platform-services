package com.workflowplatform.core.identityaccess.authentication.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy chặn truy cập đối với tài khoản bị vô hiệu hóa hoặc xóa mềm.
 */
public final class DisabledAccountPolicy {

    public void validateActive(boolean isDisabled) {
        if (isDisabled) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Tài khoản đã bị vô hiệu hóa hoặc không còn tồn tại trên hệ thống"
            );
        }
    }
}