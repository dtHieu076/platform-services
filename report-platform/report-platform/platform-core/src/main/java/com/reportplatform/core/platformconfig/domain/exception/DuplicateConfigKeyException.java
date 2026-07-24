package com.reportplatform.core.platformconfig.domain.exception;

import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.shared.domain.exception.ConflictException;

public class DuplicateConfigKeyException extends RuntimeException implements ConflictException {
    private static final String CODE = "PLATFORM_CONFIG_KEY_DUPLICATED";
    public DuplicateConfigKeyException(ConfigKey key) { super("PlatformConfig key already exists: " + key); }
    @Override public String errorCode() { return CODE; }
}
