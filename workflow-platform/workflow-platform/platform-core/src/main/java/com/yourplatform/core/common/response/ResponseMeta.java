package com.yourplatform.core.common.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Meta block attached to every API response â€” matches spec Â§1.3.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseMeta {

    private String requestId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private OffsetDateTime timestamp;

    /**
     * Builds a fresh meta block with a random request id and the current
     * server timestamp. Call this exactly once per response.
     */
    public static ResponseMeta now() {
        return ResponseMeta.builder()
                .requestId(UUID.randomUUID().toString())
                .timestamp(OffsetDateTime.now())
                .build();
    }
}
