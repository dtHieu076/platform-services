package com.workflowplatform.core.identityaccess.team.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy kiểm tra tính hợp lệ khi tạo mới Team.
 */
public final class TeamCreationPolicy {

    public void validate(boolean slugAlreadyExists) {
        if (slugAlreadyExists) {
            throw new BusinessException(
                    ErrorCode.TEAM_SLUG_ALREADY_EXISTS,
                    "Mã slug định danh Team đã tồn tại trên hệ thống. Vui lòng chọn slug khác."
            );
        }
    }
}
