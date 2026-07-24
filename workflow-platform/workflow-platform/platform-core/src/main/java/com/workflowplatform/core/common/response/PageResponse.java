package com.workflowplatform.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Standard paginated-list response envelope (spec Â§1.3). Wraps any
 * Spring Data {@link Page} into the platform's public pagination shape.
 *
 * @param <T> type of each item in data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PageResponse<T> {

    private boolean success;
    private List<T> data;
    private Pagination pagination;
    private ResponseMeta meta;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Pagination {
        private int page;
        private int pageSize;
        private long totalItems;
        private int totalPages;
    }

    public static <T> PageResponse<T> of(List<T> items, int page, int pageSize, long totalItems) {
        int totalPages = pageSize == 0 ? 0 : (int) Math.ceil((double) totalItems / pageSize);
        return PageResponse.<T>builder()
                .success(true)
                .data(items)
                .pagination(Pagination.builder()
                        .page(page)
                        .pageSize(pageSize)
                        .totalItems(totalItems)
                        .totalPages(totalPages)
                        .build())
                .meta(ResponseMeta.now())
                .build();
    }

    /**
     * Convenience overload: maps a Spring Data {@link Page} of entities
     * directly into a PageResponse of DTOs using the given mapper.
     */
    public static <E, T> PageResponse<T> fromPage(Page<E> page, Function<E, T> mapper) {
        List<T> items = page.getContent().stream().map(mapper).toList();
        return PageResponse.<T>builder()
                .success(true)
                .data(items)
                .pagination(Pagination.builder()
                        .page(page.getNumber() + 1)
                        .pageSize(page.getSize())
                        .totalItems(page.getTotalElements())
                        .totalPages(page.getTotalPages())
                        .build())
                .meta(ResponseMeta.now())
                .build();
    }
}
