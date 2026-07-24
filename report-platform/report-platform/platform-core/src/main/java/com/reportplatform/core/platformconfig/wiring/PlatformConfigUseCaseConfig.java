package com.reportplatform.core.platformconfig.wiring;

import com.reportplatform.core.platformconfig.application.port.in.*;
import com.reportplatform.core.platformconfig.application.port.out.*;
import com.reportplatform.core.platformconfig.application.usecase.*;
import com.reportplatform.core.platformconfig.infrastructure.transaction.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlatformConfigUseCaseConfig {

    @Bean
    CreateConfigUseCase createConfigUseCase(PlatformConfigRepository r,
                                            PlatformConfigEventPublisher p, PlatformConfigCache c) {
        return new TransactionalCreateConfigUseCase(new CreateConfigUseCaseImpl(r, p, c));
    }

    @Bean
    UpdateConfigUseCase updateConfigUseCase(PlatformConfigRepository r,
                                            PlatformConfigEventPublisher p, PlatformConfigCache c) {
        return new TransactionalUpdateConfigUseCase(new UpdateConfigUseCaseImpl(r, p, c));
    }

    @Bean
    GetConfigUseCase getConfigUseCase(PlatformConfigReadModel rm, PlatformConfigCache c) {
        return new GetConfigUseCaseImpl(rm, c);
    }

    @Bean
    GetConfigOrThrowUseCase getConfigOrThrowUseCase(GetConfigUseCase getUseCase) {
        return new GetConfigOrThrowUseCaseImpl(getUseCase);
    }

    @Bean
    ListConfigsUseCase listConfigsUseCase(PlatformConfigReadModel rm) {
        return new ListConfigsUseCaseImpl(rm);
    }
}
