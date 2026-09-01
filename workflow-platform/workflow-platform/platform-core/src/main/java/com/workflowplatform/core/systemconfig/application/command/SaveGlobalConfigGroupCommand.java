package com.workflowplatform.core.systemconfig.application.command;

import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record SaveGlobalConfigGroupCommand(
        ConfigGroup configGroup,
        Map<ConfigKey, ConfigValue> keyValues,
        Set<ConfigKey> secretKeys,
        UUID updatedBy) {
    public SaveGlobalConfigGroupCommand {
        keyValues = Collections.unmodifiableMap(new LinkedHashMap<>(keyValues));
        secretKeys = Set.copyOf(secretKeys);
    }
}
