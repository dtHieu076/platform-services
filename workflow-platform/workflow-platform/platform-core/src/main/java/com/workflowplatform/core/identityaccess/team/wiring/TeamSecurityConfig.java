package com.workflowplatform.core.identityaccess.team.wiring;

import com.workflowplatform.core.identityaccess.team.application.port.out.CurrentActorPort;
import com.workflowplatform.core.identityaccess.team.infrastructure.security.CurrentActorAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TeamSecurityConfig {

    @Bean
    public CurrentActorPort teamCurrentActorPort() {
        return new CurrentActorAdapter();
    }
}
