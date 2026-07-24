package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * Ánh xạ 1 tham số JRXML với 1 field trong incoming_data JSON.
 * Nếu {@code jsonPath} null → dùng default từ JRXML (nếu có).
 *
 * @param jrxmlParamName tên tham số trong JRXML (khớp với TemplateParameter.name)
 * @param jsonPath        JSONPath trỏ vào field data — VD "$.invoice.total"
 * @param required        param bắt buộc phải resolve được từ data
 */
public record ParameterBinding(
        String jrxmlParamName,
        String jsonPath,
        boolean required
) implements ValueObject {

    public ParameterBinding {
        Objects.requireNonNull(jrxmlParamName, "jrxmlParamName");
        if (jrxmlParamName.isBlank() || jrxmlParamName.length() > 128) {
            throw new IllegalArgumentException("jrxmlParamName length 1..128");
        }
        if (jsonPath != null && jsonPath.length() > 500) {
            throw new IllegalArgumentException("jsonPath length <= 500");
        }
    }
}
