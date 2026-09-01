package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.domain.policy.UserTaskReadScopePolicy;
import com.workflowplatform.core.usertask.infrastructure.security.CurrentUserTaskActorAdapter;
import com.workflowplatform.core.usertask.infrastructure.security.UserTaskScopeAuthorizationAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskSecurityConfig {

    @Bean
    CurrentUserTaskActorPort currentUserTaskActorPort(ActorContextPort actorContext) {
        return new CurrentUserTaskActorAdapter(
                actorContext
        );
    }

    @Bean
    UserTaskScopeAuthorizationPort userTaskScopeAuthorizationPort(UserTaskReadScopePolicy policy) {
        return new UserTaskScopeAuthorizationAdapter(
                policy
        );
    }
}