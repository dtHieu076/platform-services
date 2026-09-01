package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

public record ServiceDescription(String value) {

    public ServiceDescription {
        if (value != null) {
            value = value.trim();
            if (value.length() > 2000) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_ERROR,
                        "Mô tả của Service không được vượt quá 2000 ký tự."
                );
            }
            if (value.isEmpty()) {
                value = null;
            }
        }
    }

    public static ServiceDescription of(String value) {
        return new ServiceDescription(value);
    }
}
