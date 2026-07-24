package com.reportplatform.core.platformconfig.domain.exception;

import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.shared.domain.exception.NotFoundException;

public class ConfigKeyNotFoundException extends RuntimeException implements NotFoundException {
    private static final String CODE = "PLATFORM_CONFIG_KEY_NOT_FOUND";
    public ConfigKeyNotFoundException(ConfigKey key) { super("PlatformConfig key not found: " + key); }
    @Override public String errorCode() { return CODE; }
}
