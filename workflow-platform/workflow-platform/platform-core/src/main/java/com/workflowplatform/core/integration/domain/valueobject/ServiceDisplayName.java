package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Objects;

public record ServiceDisplayName(String value) {

    public ServiceDisplayName {
        if (value == null || value.isBlank()) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Tên hiển thị của Service không được để trống."
            );
        }
        value = value.replaceAll("\\s+", " ").trim();
        if (value.length() < 2 || value.length() > 120) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Tên hiển thị của Service phải có độ dài từ 2 đến 120 ký tự."
            );
        }
    }

    public static ServiceDisplayName of(String value) {
        return new ServiceDisplayName(value);
    }
}
