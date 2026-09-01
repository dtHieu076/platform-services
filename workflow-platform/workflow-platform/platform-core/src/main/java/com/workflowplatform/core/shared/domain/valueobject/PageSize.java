package com.workflowplatform.core.shared.domain.valueobject;

public record PageSize(int value) {
    public PageSize {
        if (value < 1) {
            value = 20;
        }
        if (value > 100) {
            value = 100;
        }
    }

    public static PageSize of(Integer value) {
        return new PageSize(value == null ? 20 : value);
    }
}
