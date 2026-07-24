package com.reportplatform.core.platformconfig.application.port.out;

import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;

import java.util.Optional;

public interface PlatformConfigRepository {
    Optional<PlatformConfig> findByKey(ConfigKey key);
    boolean existsByKey(ConfigKey key);
    PlatformConfig save(PlatformConfig config);
}
