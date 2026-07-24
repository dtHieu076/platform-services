package com.reportplatform.core.sharepermission.application.view;

import java.util.List;

public record PageView<T>(List<T> items, int page, int pageSize, long totalItems) {
    public static <T> PageView<T> of(List<T> items, int page, int pageSize, long totalItems) {
        return new PageView<>(items, page, pageSize, totalItems);
    }
}
