package com.reportplatform.core.incomingdata.infrastructure.config;

import com.reportplatform.core.incomingdata.application.port.out.IncomingDataTtlProvider;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;

import java.time.Duration;
import java.util.Objects;

/**
 * §8.1 — Cross-feature adapter.
 *
 * <p>{@code incomingdata} cần TTL runtime để tính expiresAt. Adapter này (thuộc
 * incomingdata.infrastructure) gọi tới {@code platformconfig.application} để đọc
 * config key {@code incoming_data.ttl_seconds}.
 *
 * <p>Nếu config không tồn tại → dùng default 6h.
 */
public final class PlatformConfigTtlProviderAdapter implements IncomingDataTtlProvider {

    static final String CONFIG_KEY = "incoming_data.ttl_seconds";
    static final Duration DEFAULT_TTL = Duration.ofHours(6);

    private final GetConfigUseCase getConfigUseCase;

    public PlatformConfigTtlProviderAdapter(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public Duration getTtl() {
        return getConfigUseCase.execute(new GetConfigQuery(CONFIG_KEY))
                .flatMap(v -> {
                    try {
                        return java.util.Optional.of(Duration.ofSeconds(Long.parseLong(v.value())));
                    } catch (NumberFormatException ex) {
                        return java.util.Optional.<Duration>empty();
                    }
                })
                .orElse(DEFAULT_TTL);
    }
}
