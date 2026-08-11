package com.reportplatform.core.template.infrastructure.config;

import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.template.application.port.out.TemplatePublishPolicyPort;

import java.util.Objects;

/**
 * §8.1 cross-feature adapter (mirror PlatformConfigLockoutPolicyAdapter của admin):
 * đọc key template.require_test_render_before_publish từ platform_config, fallback false.
 */
public final class PlatformConfigTemplatePublishPolicyAdapter implements TemplatePublishPolicyPort {
    static final String KEY = "template.require_test_render_before_publish";
    private final GetConfigUseCase getConfigUseCase;

    public PlatformConfigTemplatePublishPolicyAdapter(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public boolean requireTestRenderBeforePublish() {
        return getConfigUseCase.execute(new GetConfigQuery(KEY))
                .map(v -> Boolean.parseBoolean(v.value()))
                .orElse(false);
    }
}
