package com.workflowplatform.core.identityaccess.team.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Domain Policy chịu trách nhiệm sinh Slug chuẩn hóa từ Display Name (BR-UR09-02).
 */
public final class TeamSlugPolicy {

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{M}");
    private static final Pattern NON_ALPHANUMERIC_PATTERN = Pattern.compile("[^a-z0-9]+");
    private static final Pattern STRIP_HYPHENS_PATTERN = Pattern.compile("(^-|-$)");

    public String slugify(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TEAM_NAME,
                    "Tên hiển thị là bắt buộc để sinh slug định danh."
            );
        }

        // 1. Chuyển Unicode NFD và bóc tách dấu tiếng Việt
        String normalized = Normalizer.normalize(displayName.trim(), Normalizer.Form.NFD);
        String withoutDiacritics = DIACRITICS_PATTERN.matcher(normalized).replaceAll("");

        // 2. Chuyển chữ thường, thay thế ký tự đặc biệt/khoảng trắng bằng '-'
        String slug = NON_ALPHANUMERIC_PATTERN.matcher(withoutDiacritics.toLowerCase(Locale.ROOT)).replaceAll("-");
        slug = STRIP_HYPHENS_PATTERN.matcher(slug).replaceAll("");

        if (slug.isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TEAM_SLUG,
                    "Không thể tự động sinh slug từ tên hiển thị đã cung cấp. Vui lòng nhập slug thủ công."
            );
        }

        return slug.length() > 64 ? slug.substring(0, 64) : slug;
    }
}
