package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.mapper.EnvironmentViewMapper;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.domain.policy.EnvironmentPolicy;
import com.workflowplatform.core.systemconfig.infrastructure.environment.EnvironmentResolverImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigEnvironmentConfig {
    @Bean EnvironmentPolicy environmentPolicy() { return new EnvironmentPolicy(); }
    @Bean EnvironmentViewMapper environmentViewMapper() { return new EnvironmentViewMapper(); }
    @Bean EnvironmentResolver environmentResolver(EnvironmentRepository repository) { return new EnvironmentResolverImpl(repository); }
}
