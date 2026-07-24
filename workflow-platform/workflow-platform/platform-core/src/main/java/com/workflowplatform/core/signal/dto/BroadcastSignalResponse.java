package com.workflowplatform.core.signal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Response body for {@code POST /api/v1/signals/broadcast}.
 *
 * <p>
 * {@link #getSubscriberCount()} reflects Zeebe's best estimate of
 * how many instances received the signal at broadcast time. May be
 * zero, which is normal — signals silently no-op when nothing is
 * listening.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BroadcastSignalResponse {

    private Long signalKey;
    private Integer subscriberCount;
    private Instant broadcastedAt;
}