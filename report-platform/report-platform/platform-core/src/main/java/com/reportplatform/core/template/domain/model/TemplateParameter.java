package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO cho 1 tham số JRXML được trích xuất khi upload.
 * Được lưu trong Template aggregate (child collection).
 *
 * @param name          tên tham số trong JRXML ({@code <parameter name="...">})
 * @param type          kiểu dữ liệu (mapping từ class attribute)
 * @param description   nếu có {@code <parameterDescription>}
 * @param required      nếu {@code isForPrompting=true}
 * @param defaultValueExpr biểu thức default nếu có {@code <defaultValueExpression>}
 */
public record TemplateParameter(
        String name,
        ParameterType type,
        String description,
        boolean required,
        String defaultValueExpr
) implements ValueObject {

    public TemplateParameter {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        if (name.isBlank() || name.length() > 128) {
            throw new IllegalArgumentException("parameter name length 1..128");
        }
    }
}
