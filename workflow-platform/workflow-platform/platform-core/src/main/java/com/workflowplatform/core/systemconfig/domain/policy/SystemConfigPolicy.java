package com.workflowplatform.core.systemconfig.domain.policy;

import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigGroup;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.QualifiedConfigKey;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class SystemConfigPolicy {
    private static final Map<ConfigGroup, Set<ConfigKey>> WHITELIST = createWhitelist();

    private static Map<ConfigGroup, Set<ConfigKey>> createWhitelist() {
        Map<ConfigGroup, Set<ConfigKey>> values = new HashMap<>();
        values.put(ConfigGroup.INFRASTRUCTURE, keys(
                "zeebe.grpc.address",
                "zeebe.client.security.plaintext",
                "zeebe.client.security.cert_path",
                "operate.rest.base_url"));
        values.put(ConfigGroup.ENGINE, keys(
                "zeebe.auth.type",
                "zeebe.oauth.token_url",
                "zeebe.oauth.client_id",
                "zeebe.oauth.client_secret",
                "zeebe.oauth.audience",
                "zeebe.job.default_timeout_ms"));
        values.put(ConfigGroup.SECURITY, keys(
                "token.ttl_minutes",
                "password.min_length",
                "account.lockout_attempts"));
        values.put(ConfigGroup.COMMUNICATION, keys("smtp.host", "smtp.port"));
        return Map.copyOf(values);
    }

    private static Set<ConfigKey> keys(String... keys) {
        return Arrays.stream(keys)
                .map(ConfigKey::new)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Optional<ConfigKey> firstDisallowedKey(
            ConfigGroup group,
            Collection<ConfigKey> keys) {
        Set<ConfigKey> allowed = WHITELIST.getOrDefault(group, Set.of());
        return keys.stream().filter(key -> !allowed.contains(key)).findFirst();
    }

    public List<ConfigKey> incompatibleRestoreKeys(
            Collection<QualifiedConfigKey> qualifiedKeys) {
        return qualifiedKeys.stream()
                .filter(key -> !WHITELIST
                        .getOrDefault(key.group(), Set.of())
                        .contains(key.key()))
                .map(QualifiedConfigKey::key)
                .toList();
    }

    public boolean shouldTestConnection(ConfigGroup group, Boolean requested) {
        return group.isInfrastructure() && (requested == null || requested);
    }
}
