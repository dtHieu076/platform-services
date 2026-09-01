package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.EnvironmentRestMapper;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.SystemConfigRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigRestConfig {
    @Bean EnvironmentRestMapper environmentRestMapper() { return new EnvironmentRestMapper(); }
    @Bean SystemConfigRestMapper systemConfigRestMapper() { return new SystemConfigRestMapper(); }
}
