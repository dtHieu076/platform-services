package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.application.port.out.ProcessInstanceLookupPort;
import com.workflowplatform.core.usertask.infrastructure.integration.ProcessInstanceLookupAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskIntegrationConfig {
    @Bean ProcessInstanceLookupPort processInstanceLookupPort() { return new ProcessInstanceLookupAdapter(); }
}
