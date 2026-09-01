package com.workflowplatform.core.identityaccess.team.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Objects;

/**
 * Value Object đại diện cho Tên hiển thị của Team.
 * Ràng buộc: 2 đến 120 ký tự sau khi chuẩn hóa khoảng trắng (BR-UR09-01).
 */
public record TeamDisplayName(String value) {

    public TeamDisplayName {
        Objects.requireNonNull(value, "displayName must not be null");
        value = value.replaceAll("\\s+", " ").trim();
        if (value.length() < 2 || value.length() > 120) {
            throw new BusinessException(
                    ErrorCode.INVALID_TEAM_NAME,
                    "Tên hiển thị của Team phải có độ dài từ 2 đến 120 ký tự sau khi chuẩn hóa khoảng trắng."
            );
        }
    }

    public static TeamDisplayName of(String value) {
        return new TeamDisplayName(value);
    }
}
