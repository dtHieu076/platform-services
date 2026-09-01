package com.workflowplatform.core.systemconfig.application.command;

import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigValue;
import java.util.List;

public record UpdateSystemConfigCommand(
        String environment,
        ConfigGroup group,
        List<Item> configs,
        String reason,
        Boolean testConnectionBeforeSave) {
    public UpdateSystemConfigCommand {
        configs = configs == null ? List.of() : List.copyOf(configs);
    }

    public record Item(ConfigKey key, ConfigValue value) {
    }
}
