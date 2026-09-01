package com.workflowplatform.core.platform.security.config;

import com.workflowplatform.core.platform.security.context.SpringSecurityActorContextAdapter;
import com.workflowplatform.core.platform.security.context.SpringSecurityEnvironmentContextAdapter;
import com.workflowplatform.core.shared.application.context.EnvironmentContextPort;
import com.workflowplatform.core.shared.application.security.ActorContextPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityContextConfig {
    @Bean
    ActorContextPort actorContextPort() {
        return new SpringSecurityActorContextAdapter();
    }

    @Bean
    EnvironmentContextPort environmentContextPort(ActorContextPort actorContextPort) {
        return new SpringSecurityEnvironmentContextAdapter(actorContextPort);
    }
}
