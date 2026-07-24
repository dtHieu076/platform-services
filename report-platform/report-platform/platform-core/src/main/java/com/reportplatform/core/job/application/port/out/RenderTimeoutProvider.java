package com.reportplatform.core.job.application.port.out;

/**
 * Cung cấp threshold cho ChannelDecisionPolicy + retry config, đọc từ platformconfig.
 */
public interface RenderTimeoutProvider {
    /** Ngưỡng payloadBytes để AUTO chuyển ASYNC. */
    long autoChannelThresholdBytes();

    /** Số lần retry tối đa mặc định cho job. */
    int defaultMaxRetryAttempts();

    /** TTL của presigned download URL (giây). */
    long downloadUrlTtlSeconds();

    /** TTL retention của report result (giây) trước khi cleanup. */
    long resultRetentionSeconds();
}
