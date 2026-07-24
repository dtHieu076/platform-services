package com.reportplatform.core.platformconfig.application.command;

import com.reportplatform.core.platformconfig.domain.model.ConfigValueType;

public record CreateConfigCommand(String key, String rawValue, ConfigValueType type, String description) {}
