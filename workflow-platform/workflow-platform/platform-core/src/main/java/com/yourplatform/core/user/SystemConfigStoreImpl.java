package com.yourplatform.core.user;

import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.systemconfig.SystemConfigEntity;
import com.yourplatform.core.systemconfig.SystemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;

/** Default implementation of {@link SystemConfigStore}. */
@Component
@RequiredArgsConstructor
public class SystemConfigStoreImpl implements SystemConfigStore {

    private static final Set<String> SECRET_KEYS = Set.of("sso.client_secret");

    private final SystemConfigRepository systemConfigRepository;
    private final AuthContextService authContextService;

    @Override
    @Transactional
    public void saveGroup(String configGroup, Map<String, String> keyValues) {
        // Step 1: resolve the updating user (best-effort, may be absent for system-initiated calls)
        var currentUser = authContextService.getCurrentUser().orElse(null);

        // Step 2: upsert each key/value pair, marking known secret keys
        for (var entry : keyValues.entrySet()) {
            SystemConfigEntity entity = systemConfigRepository
                    .findByEnvironmentIdAndConfigGroupAndConfigKey(null, configGroup, entry.getKey())
                    .orElseGet(SystemConfigEntity::new);
            entity.setEnvironmentId(null);
            entity.setConfigGroup(configGroup);
            entity.setConfigKey(entry.getKey());
            entity.setPreviousValue(entity.getConfigValue());
            entity.setConfigValue(entry.getValue());
            entity.setIsSecret(SECRET_KEYS.contains(entry.getKey()));
            entity.setVersion((entity.getVersion() == null ? 0 : entity.getVersion()) + 1);
            entity.setUpdatedBy(currentUser == null ? null : currentUser.getId());
            entity.setUpdatedAt(OffsetDateTime.now());
            systemConfigRepository.save(entity);
        }
    }
}
