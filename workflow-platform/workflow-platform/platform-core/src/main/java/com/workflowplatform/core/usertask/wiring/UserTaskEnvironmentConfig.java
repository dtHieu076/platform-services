package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.infrastructure.environment.SystemConfigUserTaskEnvironmentAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskEnvironmentConfig {
    @Bean UserTaskEnvironmentPort userTaskEnvironmentPort(EnvironmentResolver resolver) { return new SystemConfigUserTaskEnvironmentAdapter(resolver); }
}
