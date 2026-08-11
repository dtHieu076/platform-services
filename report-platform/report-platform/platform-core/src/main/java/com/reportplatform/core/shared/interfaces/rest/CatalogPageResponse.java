package com.reportplatform.core.shared.interfaces.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Catalog-specific page envelope for US-040 S6. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CatalogPageResponse<T>(
        List<T> items,
        int page,
        int pageSize,
        long totalItems,
        String emptyHint
) {
    public static <T> CatalogPageResponse<T> of(
            List<T> items,
            int page,
            int pageSize,
            long totalItems,
            String emptyHint
    ) {
        boolean empty = totalItems == 0 && (items == null || items.isEmpty());
        return new CatalogPageResponse<>(items, page, pageSize, totalItems, empty ? emptyHint : null);
    }
}
