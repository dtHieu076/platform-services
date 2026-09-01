package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;
import com.workflowplatform.core.systemconfig.application.port.in.GlobalSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.GlobalSystemConfigRepository;
import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

public final class GlobalSystemConfigUseCaseImpl implements GlobalSystemConfigUseCase {
    private final GlobalSystemConfigRepository repository;
    private final Clock clock;

    public GlobalSystemConfigUseCaseImpl(
            GlobalSystemConfigRepository repository,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void saveGroup(SaveGlobalConfigGroupCommand command) {
        command.keyValues().forEach((key, value) -> {
            SystemConfiguration current = repository
                    .find(command.configGroup(), key)
                    .orElseGet(() -> SystemConfiguration.createEmpty(
                            null, command.configGroup(), key));
            repository.save(current.changeValue(
                    value,
                    command.secretKeys().contains(key),
                    command.updatedBy(),
                    clock.instant()));
        });
    }

    @Override
    public Optional<String> getValue(String configKey) {
        return repository.findValueByKey(new ConfigKey(configKey))
                .map(value -> value.value());
    }
}
