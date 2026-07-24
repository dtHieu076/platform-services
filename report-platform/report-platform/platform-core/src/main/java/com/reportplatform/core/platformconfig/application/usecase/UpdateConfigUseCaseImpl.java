package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.command.UpdateConfigCommand;
import com.reportplatform.core.platformconfig.application.port.in.UpdateConfigUseCase;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigCache;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigEventPublisher;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigRepository;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.exception.ConfigKeyNotFoundException;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.ConfigValue;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;

import java.util.Objects;

public final class UpdateConfigUseCaseImpl implements UpdateConfigUseCase {

    private final PlatformConfigRepository repository;
    private final PlatformConfigEventPublisher publisher;
    private final PlatformConfigCache cache;

    public UpdateConfigUseCaseImpl(PlatformConfigRepository r, PlatformConfigEventPublisher p,
                                   PlatformConfigCache c) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.cache = Objects.requireNonNull(c);
    }

    @Override
    public ConfigView execute(UpdateConfigCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConfigKey key = ConfigKey.of(cmd.key());
        PlatformConfig config = repository.findByKey(key)
                .orElseThrow(() -> new ConfigKeyNotFoundException(key));
        config.changeValue(ConfigValue.of(cmd.rawValue(), cmd.type()));
        PlatformConfig saved = repository.save(config);

        ConfigView view = ConfigViewFactory.of(saved);
        cache.put(key, view);
        publisher.publishAll(saved.pullDomainEvents());
        return view;
    }
}
