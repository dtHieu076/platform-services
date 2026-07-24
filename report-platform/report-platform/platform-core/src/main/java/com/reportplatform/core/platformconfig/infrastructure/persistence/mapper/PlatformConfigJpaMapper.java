package com.reportplatform.core.platformconfig.infrastructure.persistence.mapper;

import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.ConfigValue;
import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;
import com.reportplatform.core.platformconfig.infrastructure.persistence.entity.PlatformConfigJpaEntity;

public final class PlatformConfigJpaMapper {
    private PlatformConfigJpaMapper() {}

    public static PlatformConfigJpaEntity toJpa(PlatformConfig c) {
        PlatformConfigJpaEntity e = new PlatformConfigJpaEntity();
        e.setId(c.id());
        e.setConfigKey(c.key().value());
        e.setConfigValue(c.value().raw());
        e.setValueType(c.value().type().name());
        e.setDescription(c.description());
        return e;
    }

    public static PlatformConfig toDomain(PlatformConfigJpaEntity e) {
        return PlatformConfig.reconstitute(
                e.getId(),
                ConfigKey.of(e.getConfigKey()),
                ConfigValue.of(e.getConfigValue(), ConfigValueType.valueOf(e.getValueType())),
                e.getDescription()
        );
    }
}
