package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.infrastructure.zeebe.ZeebeUserTaskCommandAdapter;
import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskZeebeConfig {

    @Bean
    ZeebeUserTaskCommandPort zeebeUserTaskCommandPort(ZeebeClient client) {
        return new ZeebeUserTaskCommandAdapter(client);
    }
}