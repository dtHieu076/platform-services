package com.reportplatform.core.admin.infrastructure.config;

import com.reportplatform.core.admin.application.port.out.LockoutPolicyPort;
import com.reportplatform.core.admin.domain.model.LockoutPolicy;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;

import java.time.Duration;
import java.util.Objects;

/**
 * §8.1 — Cross-feature adapter (giống job/PlatformConfigTimeoutAdapter): đọc lockout
 * config từ platformconfig, có default fallback nếu key thiếu.
 */
public final class PlatformConfigLockoutPolicyAdapter implements LockoutPolicyPort {

    static final String KEY_MAX_ATTEMPTS = "security.lockout.max_failed_attempts";
    static final String KEY_DURATION_MIN = "security.lockout.duration_minutes";

    static final int DEFAULT_MAX_ATTEMPTS = 5;
    static final long DEFAULT_DURATION_MIN = 15L;

    private final GetConfigUseCase getConfigUseCase;

    public PlatformConfigLockoutPolicyAdapter(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public LockoutPolicy current() {
        int maxAttempts = (int) longConfig(KEY_MAX_ATTEMPTS, DEFAULT_MAX_ATTEMPTS);
        long minutes = longConfig(KEY_DURATION_MIN, DEFAULT_DURATION_MIN);
        return new LockoutPolicy(maxAttempts, Duration.ofMinutes(minutes));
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