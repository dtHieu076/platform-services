package com.workflowplatform.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Standard single-resource response envelope used by every non-list
 * endpoint in the platform (spec Â§1.3). Always build this via the static
 * factory methods â€” never construct it manually in a controller.
 *
 * @param <T> type of the payload carried in data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private T data;
    private ErrorDetail error;
    private ResponseMeta meta;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .meta(ResponseMeta.now())
                .build();
    }

    public static <T> ApiResponse<T> error(String code, String message, List<Object> details) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorDetail.builder()
                        .code(code)
                        .message(message)
                        .details(details)
                        .build())
                .meta(ResponseMeta.now())
                .build();
    }
}
