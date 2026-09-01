package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.usertask.interfaces.rest.mapper.UserTaskRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskRestConfig {
    @Bean UserTaskRestMapper userTaskRestMapper() { return new UserTaskRestMapper(); }
}
