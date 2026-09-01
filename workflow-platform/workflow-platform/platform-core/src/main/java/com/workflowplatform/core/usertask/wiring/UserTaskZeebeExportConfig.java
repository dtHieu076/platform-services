package com.workflowplatform.core.usertask.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.usertask.infrastructure.zeebeexport.UserTaskZeebeExportAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskZeebeExportConfig {
    @Bean
    ZeebeExportRecordHandler userTaskZeebeExportRecordHandler() {
        return new UserTaskZeebeExportAdapter();
    }
}
