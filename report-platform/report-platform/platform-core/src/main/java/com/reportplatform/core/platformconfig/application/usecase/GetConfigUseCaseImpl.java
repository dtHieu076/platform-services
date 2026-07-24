package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigCache;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigReadModel;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;

import java.util.Objects;
import java.util.Optional;

/**
 * Read-through cache:
 *   cache.get(key) → nếu có, return
 *   else readModel.findByKey(key) → put vào cache → return
 * Nếu không tồn tại ở readmodel → return Optional.empty (không throw).
 */
public final class GetConfigUseCaseImpl implements GetConfigUseCase {

    private final PlatformConfigReadModel readModel;
    private final PlatformConfigCache cache;

    public GetConfigUseCaseImpl(PlatformConfigReadModel rm, PlatformConfigCache c) {
        this.readModel = Objects.requireNonNull(rm);
        this.cache = Objects.requireNonNull(c);
    }

    @Override
    public Optional<ConfigView> execute(GetConfigQuery q) {
        Objects.requireNonNull(q, "query");
        ConfigKey key = ConfigKey.of(q.key());
        Optional<ConfigView> cached = cache.get(key);
        if (cached.isPresent()) return cached;
        Optional<ConfigView> found = readModel.findByKey(key);
        found.ifPresent(v -> cache.put(key, v));
        return found;
    }
}
