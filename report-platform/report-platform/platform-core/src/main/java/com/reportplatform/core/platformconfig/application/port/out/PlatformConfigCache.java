package com.reportplatform.core.platformconfig.application.port.out;

import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;

import java.util.Optional;

/**
 * Cache layer cho config — Redis hoặc in-memory.
 * Adapter tự chọn TTL cache; nếu key không có trong cache, application service
 * fallback qua repository/readmodel rồi warm cache.
 */
public interface PlatformConfigCache {
    Optional<ConfigView> get(ConfigKey key);
    void put(ConfigKey key, ConfigView view);
    void evict(ConfigKey key);
}
