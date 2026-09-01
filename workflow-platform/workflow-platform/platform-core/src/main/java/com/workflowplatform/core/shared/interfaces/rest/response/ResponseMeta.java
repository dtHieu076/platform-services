package com.workflowplatform.core.shared.interfaces.rest.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseMeta {
    private String requestId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant timestamp;

    public static ResponseMeta of(String requestId, Instant timestamp) {
        return ResponseMeta.builder()
                .requestId(requireRequestId(requestId))
                .timestamp(Objects.requireNonNull(timestamp, "timestamp"))
                .build();
    }

    /** Compatibility factory for callers not yet connected to correlation/clock ports. */
    public static ResponseMeta now() {
        return of(UUID.randomUUID().toString(), Instant.now());
    }

    private static String requireRequestId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("REQUEST_ID_REQUIRED");
        }
        return value.trim();
    }
}
