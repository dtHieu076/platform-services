package com.workflowplatform.core.systemconfig.application.port.out;

import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import java.util.Optional;

public interface GlobalSystemConfigRepository {
    Optional<SystemConfiguration> find(ConfigGroup group, ConfigKey key);
    SystemConfiguration save(SystemConfiguration configuration);
    Optional<ConfigValue> findValueByKey(ConfigKey key);
}
