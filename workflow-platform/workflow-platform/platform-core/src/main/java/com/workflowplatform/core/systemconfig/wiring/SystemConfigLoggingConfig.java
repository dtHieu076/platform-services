package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.port.out.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.infrastructure.logging.HttpSystemLogQueryAdapter;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.SystemLogRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigLoggingConfig {
    @Bean SystemLogQueryPort systemLogQueryPort() { return new HttpSystemLogQueryAdapter(); }
    @Bean SystemLogRestMapper systemLogRestMapper() { return new SystemLogRestMapper(); }
}
