package com.workflowplatform.core.systemconfig.domain.valueobject;

import java.util.Objects;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

public record QualifiedConfigKey(ConfigGroup group, ConfigKey key) {
    private static final String SEPARATOR = ".";

    public QualifiedConfigKey {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(key, "key");
    }

    public String value() {
        return group.value() + SEPARATOR + key.value();
    }

    public static QualifiedConfigKey parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw BusinessException.of(ErrorCode.RESTORE_FORMAT_INCOMPATIBLE, "Qualified config key is required");
        }
        int separator = raw.indexOf(SEPARATOR);
        if (separator <= 0 || separator == raw.length() - 1) {
            throw BusinessException.of(ErrorCode.RESTORE_FORMAT_INCOMPATIBLE, "Invalid qualified config key: " + raw);
        }
        return new QualifiedConfigKey(
                new ConfigGroup(raw.substring(0, separator)),
                new ConfigKey(raw.substring(separator + 1)));
    }
}
