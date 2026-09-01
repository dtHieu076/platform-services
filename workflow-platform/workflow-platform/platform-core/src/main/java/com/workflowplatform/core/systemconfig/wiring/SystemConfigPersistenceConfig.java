package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.port.out.*;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.systemconfig.infrastructure.persistence.repository.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigPersistenceConfig {
    @Bean EnvironmentJpaMapper environmentJpaMapper() { return new EnvironmentJpaMapper(); }
    @Bean SystemConfigJpaMapper systemConfigJpaMapper() { return new SystemConfigJpaMapper(); }
    @Bean EnvironmentRepository environmentRepository(EnvironmentSpringDataRepository repository, EnvironmentJpaMapper mapper) { return new JpaEnvironmentRepositoryAdapter(repository, mapper); }
    @Bean GlobalSystemConfigRepository globalSystemConfigRepository(SystemConfigSpringDataRepository repository, SystemConfigJpaMapper mapper) { return new JpaGlobalSystemConfigRepositoryAdapter(repository, mapper); }
    @Bean SystemConfigRepositoryPort systemConfigRepositoryPort(SystemConfigSpringDataRepository repository, SystemConfigJpaMapper mapper) { return new JpaSystemConfigRepositoryAdapter(repository, mapper); }
}
