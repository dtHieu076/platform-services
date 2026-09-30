package com.workflowplatform.core.identityaccess.team.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TeamSlugPolicy {

    private static final int MAX_SLUG_LENGTH = 64;
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_HYPHENS = Pattern.compile("^-+|-+$");

    public String slugify(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_TEAM_NAME, "Tên hiển thị là bắt buộc để sinh slug định danh.");
        }

        String asciiVietnamese = removeVietnameseDiacritics(displayName);
        String slug = NON_ALPHANUMERIC.matcher(asciiVietnamese.toLowerCase(Locale.ROOT)).replaceAll("-");

        slug = EDGE_HYPHENS.matcher(slug).replaceAll("");

        if (slug.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_TEAM_SLUG,
                    "Không thể tự động sinh slug từ tên hiển thị. " + "Vui lòng nhập slug thủ công.");
        }

        return slug.length() > MAX_SLUG_LENGTH ? slug.substring(0, MAX_SLUG_LENGTH) : slug;
    }

    private String removeVietnameseDiacritics(String value) {
        String decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD);
        String withoutCombiningMarks = COMBINING_MARKS.matcher(decomposed).replaceAll("");

        return withoutCombiningMarks.replace('đ', 'd').replace('Đ', 'D');
    }
}