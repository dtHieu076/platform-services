package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.infrastructure.environment.EnvironmentResolverAdapter;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import org.springframework.context.annotation.*;

@Configuration
public class IntegrationEnvironmentConfig {
    @Bean EnvironmentResolverPort integrationEnvironmentResolverPort(EnvironmentResolver resolver){return new EnvironmentResolverAdapter(resolver);}
}
