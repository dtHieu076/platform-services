package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Locale;

public enum CommunicationMode {
    REST_POLLING,
    KAFKA;

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static CommunicationMode from(String value) {
        if (value == null || value.isBlank()) {
            return REST_POLLING;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(
                    ErrorCode.INVALID_TRANSPORT_CONFIG,
                    "Loại kênh giao tiếp '" + value + "' không được hỗ trợ. Chỉ chấp nhận REST_POLLING hoặc KAFKA."
            );
        }
    }
}
