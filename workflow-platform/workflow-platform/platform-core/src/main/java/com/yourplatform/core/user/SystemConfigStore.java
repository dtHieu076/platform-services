package com.yourplatform.core.user;

import java.util.Map;

/**
 * Thin facade over {@link com.yourplatform.core.systemconfig.SystemConfigRepository}
 * exposed to the "user" package (SSO config) so it does not need to depend
 * on the full SystemConfigService orchestration (which also runs Zeebe
 * connection tests irrelevant to SSO settings).
 */
public interface SystemConfigStore {

    /** Saves or updates a batch of config_key/config_value pairs under the given group, global (no environment) scope. */
    void saveGroup(String configGroup, Map<String, String> keyValues);
}
