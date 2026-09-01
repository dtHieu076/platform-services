package com.workflowplatform.core.shared.domain.valueobject;

public record PageNumber(int value) {
    public PageNumber {
        if (value < 1) {
            value = 1;
        }
    }

    public static PageNumber of(Integer value) {
        return new PageNumber(value == null ? 1 : value);
    }
}
