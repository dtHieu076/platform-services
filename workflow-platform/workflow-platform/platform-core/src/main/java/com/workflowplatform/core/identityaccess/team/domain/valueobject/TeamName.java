package com.workflowplatform.core.identityaccess.team.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object đại diện cho Slug (Mã định danh duy nhất) của Team.
 * Ràng buộc: ^[a-z0-9_-]+$ và độ dài tối đa 64 ký tự (BR-UR09-02).
 */
public record TeamName(String value) {

    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9_-]{1,64}$");

    public TeamName {
        Objects.requireNonNull(value, "teamName must not be null");
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!SLUG_PATTERN.matcher(value).matches()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TEAM_SLUG,
                    "Mã định danh Team (slug) không hợp lệ. Phải có độ dài từ 1 đến 64 ký tự và chỉ chứa chữ thường, số, dấu gạch nối hoặc gạch dưới."
            );
        }
    }

    public static TeamName of(String value) {
        return new TeamName(value);
    }
}
