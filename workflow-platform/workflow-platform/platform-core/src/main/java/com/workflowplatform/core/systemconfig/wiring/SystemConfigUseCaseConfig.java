package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.systemconfig.application.mapper.*;
import com.workflowplatform.core.systemconfig.domain.policy.SystemConfigPolicy;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigUseCaseConfig {
    @Bean Clock systemConfigClock() { return Clock.systemUTC(); }
    @Bean SystemConfigPolicy systemConfigPolicy() { return new SystemConfigPolicy(); }
    @Bean SystemConfigExportViewMapper systemConfigExportViewMapper() { return new SystemConfigExportViewMapper(); }
    @Bean SystemConfigRestoreViewMapper systemConfigRestoreViewMapper() { return new SystemConfigRestoreViewMapper(); }
    @Bean SystemConfigUpdateViewMapper systemConfigUpdateViewMapper() { return new SystemConfigUpdateViewMapper(); }
}
