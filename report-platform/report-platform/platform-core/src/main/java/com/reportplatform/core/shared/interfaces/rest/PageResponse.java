package com.reportplatform.core.shared.interfaces.rest;

import java.util.List;

/**
 * Envelope phân trang dùng ở tầng interfaces.
 * KHÔNG dùng ở tầng application (application dùng dto/view riêng).
 */
public record PageResponse<T>(List<T> items, int page, int pageSize, long totalItems) {

    public static <T> PageResponse<T> of(List<T> items, int page, int pageSize, long totalItems) {
        return new PageResponse<>(items, page, pageSize, totalItems);
    }
}
