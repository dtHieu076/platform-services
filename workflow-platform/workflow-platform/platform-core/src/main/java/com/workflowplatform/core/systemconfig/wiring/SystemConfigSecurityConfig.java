package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.systemconfig.application.port.out.CurrentActorPort;
import com.workflowplatform.core.systemconfig.infrastructure.security.CurrentActorAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigSecurityConfig {

    @Bean
    CurrentActorPort systemConfigCurrentActorPort(ActorContextPort actorContext) {
        return new CurrentActorAdapter(actorContext);
    }
}