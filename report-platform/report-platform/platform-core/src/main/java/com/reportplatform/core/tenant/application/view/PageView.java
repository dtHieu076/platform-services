package com.reportplatform.core.tenant.application.view;

import java.util.List;

/**
 * Envelope phân trang dùng ở tầng application.
 * KHÔNG dùng shared.interfaces.rest.PageResponse (tầng REST).
 */
public record PageView<T>(List<T> items, int page, int pageSize, long totalItems) {
    public static <T> PageView<T> of(List<T> items, int page, int pageSize, long totalItems) {
        return new PageView<>(items, page, pageSize, totalItems);
    }
}
