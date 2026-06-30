package com.reportplatform.core.platformconfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformConfigService {

    private final PlatformConfigRepository platformConfigRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String getValue(String key, UUID tenantId) {
        // Step 1: Check tenant-specific override
        if (tenantId != null) {
            Optional<PlatformConfigEntity> config = platformConfigRepository.findByTenantAndKey(tenantId, key);
            if (config.isPresent()) {
                return config.get().getConfigValue();
            }
        }

        // Step 2: Fallback to global configuration & Step 3: Return raw value
        return platformConfigRepository.findGlobalByKey(key)
                .map(PlatformConfigEntity::getConfigValue)
                .orElse(null);
    }

    public Integer getIntValue(String key, UUID tenantId) {
        // Step 1: Resolve raw configuration string
        String val = getValue(key, tenantId);
        if (val == null)
            return null;

        try {
            // Step 2: Deserialize raw value to integer
            JsonNode node = objectMapper.readTree(val);
            return node.asInt();
        } catch (Exception e) {
            // Step 3: Handle parsing exception
            log.warn("Malformed config integer value for key {}: {}", key, val);
            return null;
        }
    }

    public Boolean getBooleanValue(String key, UUID tenantId) {
        // Step 1: Resolve raw configuration string
        String val = getValue(key, tenantId);
        if (val == null)
            return null;

        try {
            // Step 2: Deserialize raw value to boolean
            JsonNode node = objectMapper.readTree(val);
            return node.asBoolean();
        } catch (Exception e) {
            // Step 3: Handle parsing exception
            log.warn("Malformed config boolean value for key {}: {}", key, val);
            return null;
        }
    }
}