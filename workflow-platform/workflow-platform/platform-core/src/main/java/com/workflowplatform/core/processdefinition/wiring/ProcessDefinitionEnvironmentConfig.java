package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.EnvironmentResolverPort; import com.workflowplatform.core.processdefinition.infrastructure.environment.EnvironmentResolverAdapter; import org.springframework.context.annotation.*;

@Configuration public class ProcessDefinitionEnvironmentConfig { @Bean EnvironmentResolverPort environmentResolverPort(){return new EnvironmentResolverAdapter();} }
