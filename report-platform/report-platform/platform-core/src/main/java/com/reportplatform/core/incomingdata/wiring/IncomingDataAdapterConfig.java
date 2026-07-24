package com.reportplatform.core.incomingdata.wiring;

import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataReadModel;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataTtlProvider;
import com.reportplatform.core.incomingdata.infrastructure.config.PlatformConfigTtlProviderAdapter;
import com.reportplatform.core.incomingdata.infrastructure.messaging.IncomingDataEventPublisherAdapter;
import com.reportplatform.core.incomingdata.infrastructure.persistence.repository.IncomingDataRepositoryAdapter;
import com.reportplatform.core.incomingdata.infrastructure.persistence.repository.IncomingDataSpringDataRepository;
import com.reportplatform.core.incomingdata.infrastructure.readmodel.IncomingDataReadModelAdapter;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
class IncomingDataAdapterConfig {

    @Bean
    IncomingDataRepository incomingDataRepository(IncomingDataSpringDataRepository sd) {
        return new IncomingDataRepositoryAdapter(sd);
    }

    @Bean
    IncomingDataReadModel incomingDataReadModel(JdbcTemplate jdbc) {
        return new IncomingDataReadModelAdapter(jdbc);
    }

    @Bean
    IncomingDataEventPublisher incomingDataEventPublisher(ApplicationEventPublisher pub) {
        return new IncomingDataEventPublisherAdapter(pub);
    }

    @Bean
    IncomingDataTtlProvider incomingDataTtlProvider(GetConfigUseCase getConfigUseCase) {
        return new PlatformConfigTtlProviderAdapter(getConfigUseCase);
    }
}
