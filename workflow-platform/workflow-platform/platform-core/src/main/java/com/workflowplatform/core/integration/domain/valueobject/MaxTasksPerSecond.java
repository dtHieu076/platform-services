package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.math.BigDecimal;

public record MaxTasksPerSecond(BigDecimal value) {

    public MaxTasksPerSecond {
        if (value != null) {
            if (value.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(BigDecimal.valueOf(50000)) > 0) {
                throw new BusinessException(
                        ErrorCode.INVALID_LOAD_LIMIT,
                        "Tốc độ kéo việc tối đa mỗi giây (maxTasksPerSecond) phải lớn hơn 0 và không vượt quá 50,000."
                );
            }
        }
    }

    public static MaxTasksPerSecond of(BigDecimal value) {
        return new MaxTasksPerSecond(value == null ? BigDecimal.valueOf(100.0) : value);
    }
}
