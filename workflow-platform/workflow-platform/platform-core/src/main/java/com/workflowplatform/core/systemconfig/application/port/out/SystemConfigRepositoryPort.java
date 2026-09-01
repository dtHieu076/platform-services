package com.workflowplatform.core.systemconfig.application.port.out;

import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SystemConfigRepositoryPort {
    Optional<SystemConfiguration> find(UUID environmentId, ConfigGroup group, ConfigKey key);
    List<SystemConfiguration> findByEnvironment(UUID environmentId);
    SystemConfiguration save(SystemConfiguration configuration);
}
