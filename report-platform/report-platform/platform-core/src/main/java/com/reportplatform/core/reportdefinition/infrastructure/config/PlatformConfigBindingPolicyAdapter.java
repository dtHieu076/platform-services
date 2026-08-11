package com.reportplatform.core.reportdefinition.infrastructure.config;

import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.reportdefinition.application.port.out.BindingPolicyPort;

import java.util.Objects;

/**
 * §8.1 cross-feature adapter (mirror PlatformConfigLockoutPolicyAdapter): đọc
 * 'definition.strict_binding' từ platform_config, fallback false (soft mode - đúng spec).
 */
public final class PlatformConfigBindingPolicyAdapter implements BindingPolicyPort {
    static final String KEY_STRICT = "definition.strict_binding";
    static final boolean DEFAULT_STRICT = false;
    private final GetConfigUseCase getConfigUseCase;

    public PlatformConfigBindingPolicyAdapter(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public boolean strictBindingMode() {
        return getConfigUseCase.execute(new GetConfigQuery(KEY_STRICT))
                .map(v -> Boolean.parseBoolean(v.value()))
                .orElse(DEFAULT_STRICT);
    }
}
