package com.workflowplatform.core.systemconfig.application.command;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record RestoreSystemConfigCommand(
        String environment,
        Map<String, Object> config,
        Boolean dryRun,
        String reason) {
    public RestoreSystemConfigCommand {
        Objects.requireNonNull(config, "config");
        config = Collections.unmodifiableMap(new LinkedHashMap<>(config));
    }
}
