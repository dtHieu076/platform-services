package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;

/**
 * VO ghi lại kết quả quyết định channel + lý do (audit/debug).
 *
 * @param channel channel cuối cùng
 * @param reason  vì sao (VD "AUTO->ASYNC: payloadBytes=2MB > threshold=1MB")
 */
public record ChannelResolved(JobChannel channel, String reason) implements ValueObject {
    public ChannelResolved {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(reason, "reason");
    }
    public static ChannelResolved of(JobChannel c, String reason) {
        return new ChannelResolved(c, reason);
    }
}
