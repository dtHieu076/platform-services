package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.command.CreateConfigCommand;
import com.reportplatform.core.platformconfig.application.port.in.CreateConfigUseCase;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigCache;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigEventPublisher;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigRepository;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.exception.DuplicateConfigKeyException;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;
import com.reportplatform.core.platformconfig.domain.model.ConfigValue;
import com.reportplatform.core.platformconfig.domain.model.PlatformConfig;

import java.util.Objects;

public final class CreateConfigUseCaseImpl implements CreateConfigUseCase {

    private final PlatformConfigRepository repository;
    private final PlatformConfigEventPublisher publisher;
    private final PlatformConfigCache cache;

    public CreateConfigUseCaseImpl(PlatformConfigRepository r, PlatformConfigEventPublisher p,
                                   PlatformConfigCache c) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.cache = Objects.requireNonNull(c);
    }

    @Override
    public ConfigView execute(CreateConfigCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ConfigKey key = ConfigKey.of(cmd.key());
        if (repository.existsByKey(key)) {
            throw new DuplicateConfigKeyException(key);
        }
        ConfigValue val = ConfigValue.of(cmd.rawValue(), cmd.type());
        PlatformConfig config = PlatformConfig.create(key, val, cmd.description());
        PlatformConfig saved = repository.save(config);

        ConfigView view = ConfigViewFactory.of(saved);
        cache.put(key, view);
        publisher.publishAll(saved.pullDomainEvents());
        return view;
    }
}
