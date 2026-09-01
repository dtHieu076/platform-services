package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object đại diện cho Service ID (Mã định danh dạng slug duy nhất của Service vệ tinh).
 * Ràng buộc regex: ^[a-z0-9_-]{1,64}$ theo US-033 và UC-SM-01.
 */
public record ServiceName(String value) {

    private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]{1,64}$");

    public ServiceName {
        if (value == null || value.isBlank()) {
            throw new BusinessException(
                    ErrorCode.SERVICE_ID_REQUIRED,
                    "Mã định danh Service ID là bắt buộc và không được để trống."
            );
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!SERVICE_ID_PATTERN.matcher(value).matches()) {
            throw new BusinessException(
                    ErrorCode.INVALID_SERVICE_NAME,
                    "Service ID '" + value + "' không hợp lệ. Phải có độ dài từ 1 đến 64 ký tự và chỉ chứa chữ thường không dấu, số, dấu gạch ngang hoặc gạch dưới."
            );
        }
    }

    public static ServiceName of(String value) {
        return new ServiceName(value);
    }
}
