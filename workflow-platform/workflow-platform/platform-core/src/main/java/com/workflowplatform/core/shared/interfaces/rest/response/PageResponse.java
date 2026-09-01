package com.workflowplatform.core.shared.interfaces.rest.response;

import java.util.List;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    private boolean success;
    private List<T> data;
    private Pagination pagination;
    private ErrorDetail error;
    private ResponseMeta meta;

    public static <T> PageResponse<T> of(List<T> items, int page, int pageSize, long totalItems) {
        int safePageSize = pageSize <= 0 ? 20 : pageSize;
        int totalPages = safePageSize == 0 ? 0 : (int) Math.ceil((double) totalItems / safePageSize);
        return PageResponse.<T>builder()
                .success(true)
                .data(items == null ? List.of() : items)
                .pagination(Pagination.builder()
                        .page(page <= 0 ? 1 : page)
                        .pageSize(safePageSize)
                        .totalItems(totalItems)
                        .totalPages(totalPages)
                        .build())
                .meta(ResponseMeta.now())
                .build();
    }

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
