package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;

final class ConfigViewFactory {
    private ConfigViewFactory() {}

    static ConfigView of(PlatformConfig c) {
        return new ConfigView(
                c.id(), c.key().value(),
                c.value().raw(), c.value().type(),
                c.description(),
                null
        );
    }
}
