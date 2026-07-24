package com.workflowplatform.core.message.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/messages/publish}.
 *
 * <p>
 * {@link #getMessageKey()} is the Zeebe-generated identifier — used
 * primarily for debugging via Zeebe Operate.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublishMessageResponse {

    private Long messageKey;
    private Instant publishedAt;
}