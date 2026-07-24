package com.workflowplatform.core.user;

import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.systemconfig.SystemConfigEntity;
import com.workflowplatform.core.systemconfig.SystemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

/**
 * Default implementation of {@link SystemConfigStore}.
 */
@Component
@RequiredArgsConstructor
public class SystemConfigStoreImpl implements SystemConfigStore {

    private static final Set<String> SECRET_KEYS = Set.of("sso.client_secret");

    private final SystemConfigRepository systemConfigRepository;
    private final AuthContextService authContextService;

    @Override
    @Transactional
    public void saveGroup(String configGroup, Map<String, String> keyValues) {
        // Step 1: Resolve the updating user context from security context
        var currentUser = authContextService.getCurrentUser().orElse(null);

        // Step 2: Upsert each key/value pair into database
        for (var entry : keyValues.entrySet()) {
            SystemConfigEntity entity = systemConfigRepository
                    .findByEnvironmentIdAndConfigGroupAndConfigKey(null, configGroup, entry.getKey())
                    .orElseGet(SystemConfigEntity::new);
            entity.setEnvironmentId(null);
            entity.setConfigGroup(configGroup);
            entity.setConfigKey(entry.getKey());
            entity.setPreviousValue(entity.getConfigValue());
            entity.setConfigValue(entry.getValue());

            // Step 2.1: Call the correct Lombok boolean setter and increment primitive
            // version
            entity.setSecret(SECRET_KEYS.contains(entry.getKey()));
            entity.setVersion(entity.getVersion() + 1);
            entity.setUpdatedBy(currentUser == null ? null : currentUser.getId());
            entity.setUpdatedAt(Instant.now());
            systemConfigRepository.save(entity);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getValue(String configKey) {
        return systemConfigRepository.findByConfigKey(configKey)
                .map(SystemConfigEntity::getConfigValue);
    }
}