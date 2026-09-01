package com.workflowplatform.core.integration.domain.valueobject;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

public record MaxConcurrentTasks(Integer value) {

    public MaxConcurrentTasks {
        if (value != null) {
            if (value < 1 || value > 10000) {
                throw new BusinessException(
                        ErrorCode.INVALID_LOAD_LIMIT,
                        "Số task xử lý đồng thời tối đa (maxConcurrentTasks) phải nằm trong khoảng từ 1 đến 10,000."
                );
            }
        }
    }

    public static MaxConcurrentTasks of(Integer value) {
        return new MaxConcurrentTasks(value == null ? 10 : value);
    }
}
