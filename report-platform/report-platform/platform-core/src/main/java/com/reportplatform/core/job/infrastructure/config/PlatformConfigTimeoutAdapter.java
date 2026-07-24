package com.reportplatform.core.job.infrastructure.config;

import com.reportplatform.core.job.application.port.out.RenderTimeoutProvider;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;

import java.util.Objects;

/**
 * §8.1 — Cross-feature adapter. Impl {@link RenderTimeoutProvider} đọc từ platformconfig.
 * Có default fallback nếu key không tồn tại.
 */
public final class PlatformConfigTimeoutAdapter implements RenderTimeoutProvider {

    static final String KEY_AUTO_THRESHOLD = "job.auto_channel.threshold_bytes";
    static final String KEY_MAX_RETRY = "job.retry.max_attempts";
    static final String KEY_DOWNLOAD_TTL = "job.download_url.ttl_seconds";
    static final String KEY_RESULT_RETENTION = "job.result.retention_seconds";

    static final long DEFAULT_AUTO_THRESHOLD = 1_048_576L;   // 1MB
    static final int DEFAULT_MAX_RETRY = 3;
    static final long DEFAULT_DOWNLOAD_TTL = 900L;           // 15 min
    static final long DEFAULT_RESULT_RETENTION = 604_800L;   // 7 days

    private final GetConfigUseCase getConfigUseCase;

    public PlatformConfigTimeoutAdapter(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public long autoChannelThresholdBytes() {
        return longConfig(KEY_AUTO_THRESHOLD, DEFAULT_AUTO_THRESHOLD);
    }

    @Override
    public int defaultMaxRetryAttempts() {
        return (int) longConfig(KEY_MAX_RETRY, DEFAULT_MAX_RETRY);
    }

    @Override
    public long downloadUrlTtlSeconds() {
        return longConfig(KEY_DOWNLOAD_TTL, DEFAULT_DOWNLOAD_TTL);
    }

    @Override
    public long resultRetentionSeconds() {
        return longConfig(KEY_RESULT_RETENTION, DEFAULT_RESULT_RETENTION);
    }

    private long longConfig(String key, long defaultVal) {
        return getConfigUseCase.execute(new GetConfigQuery(key))
                .map(v -> {
                    try { return Long.parseLong(v.value()); }
                    catch (NumberFormatException ex) { return defaultVal; }
                })
                .orElse(defaultVal);
    }
}
