package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;
import java.util.Objects;

/**
 * Ánh xạ 1 tham số JRXML với 1 field trong incoming_data JSON.
 *
 * @param jrxmlParamName        tên tham số JRXML
 * @param jsonPath              JSONPath trỏ field data — null => dùng default JRXML
 * @param required              param bắt buộc resolve được từ data
 * @param declaredType          kiểu khai báo (US-042 S4). BẮT BUỘC khi tạo qua REST.
 * @param deprecatedSinceVersion US-012 S3: version bắt đầu deprecated field (nullable).
 *                               null = còn dùng; != null = đã deprecated từ version đó.
 *                               Client KHÔNG set trực tiếp — chỉ qua hành động deprecate-field.
 */
public record ParameterBinding(
        String jrxmlParamName,
        String jsonPath,
        boolean required,
        String declaredType,
        Integer deprecatedSinceVersion
) implements ValueObject {
    public ParameterBinding {
        Objects.requireNonNull(jrxmlParamName, "jrxmlParamName");
        if (jrxmlParamName.isBlank() || jrxmlParamName.length() > 128) {
            throw new IllegalArgumentException("jrxmlParamName length 1..128");
        }
        if (jsonPath != null && jsonPath.length() > 500) {
            throw new IllegalArgumentException("jsonPath length <= 500");
        }
        if (declaredType != null && declaredType.length() > 16) {
            throw new IllegalArgumentException("declaredType length <= 16");
        }
        if (deprecatedSinceVersion != null && deprecatedSinceVersion < 1) {
            throw new IllegalArgumentException("deprecatedSinceVersion must be >= 1");
        }
    }

    /** Tạo binding chưa deprecated (dùng khi map từ input/REST). */
    public static ParameterBinding active(String name, String jsonPath, boolean required, String declaredType) {
        return new ParameterBinding(name, jsonPath, required, declaredType, null);
    }

    /** US-012 S3: đánh dấu deprecated tại version {@code v}; idempotent (giữ mốc gốc). */
    public ParameterBinding withDeprecatedSince(int v) {
        return new ParameterBinding(jrxmlParamName, jsonPath, required, declaredType,
                deprecatedSinceVersion != null ? deprecatedSinceVersion : v);
    }

    public boolean isDeprecated() { return deprecatedSinceVersion != null; }
}
