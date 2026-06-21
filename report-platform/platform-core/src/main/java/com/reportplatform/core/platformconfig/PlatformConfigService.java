package com.reportplatform.core.platformconfig;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformConfigService {

    private final PlatformConfigRepository platformConfigRepository;

    /**
     * STEP 1: Try to find tenant-specific config
     * STEP 2: If not found, fallback to global config
     * STEP 3: Return config value or default
     *
     * POST-CONDITIONS:
     * - Config value is returned (global fallback if tenant not found)
     */
    public String getValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Get value as integer
     */
    public Integer getIntValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }

    /**
     * STEP 1: Get value as boolean
     */
    public Boolean getBooleanValue(String key, UUID tenantId) {
        throw new UnsupportedOperationException("pending");
    }
}
