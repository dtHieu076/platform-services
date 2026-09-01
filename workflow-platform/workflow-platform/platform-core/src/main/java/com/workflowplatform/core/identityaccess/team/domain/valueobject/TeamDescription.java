package com.workflowplatform.core.identityaccess.team.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

/**
 * Value Object đại diện cho Mô tả của Team.
 * Ràng buộc: Tùy chọn, tối đa 500 ký tự (BR-UR09-01).
 */
public record TeamDescription(String value) {

    public TeamDescription {
        if (value != null) {
            value = value.trim();
            if (value.length() > 500) {
                throw new BusinessException(
                        ErrorCode.INVALID_TEAM_DESCRIPTION,
                        "Mô tả của Team không được vượt quá 500 ký tự."
                );
            }
            if (value.isEmpty()) {
                value = null;
            }
        }
    }

    public static TeamDescription of(String value) {
        return new TeamDescription(value);
    }
}
