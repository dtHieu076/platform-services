package com.workflowplatform.core.identityaccess.team.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Domain Policy kiểm soát cập nhật thông tin Team.
 */
public final class TeamUpdatePolicy {

    public void validate(boolean deleted) {
        if (deleted) {
            throw new BusinessException(
                    ErrorCode.TEAM_ALREADY_DELETED,
                    "Không thể cập nhật thông tin Team đã bị xóa mềm."
            );
        }
    }

    public void validateSlugImmutable(String existingSlug, String incomingSlug) {
        if (incomingSlug != null && !incomingSlug.isBlank() && !existingSlug.equalsIgnoreCase(incomingSlug.trim())) {
            throw new BusinessException(
                    ErrorCode.TEAM_SLUG_IMMUTABLE,
                    "Mã định danh slug của Team là thuộc tính bất biến và không được phép chỉnh sửa."
            );
        }
    }
}
