package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.infrastructure.zeebeexport.ProcessInstanceZeebeExportAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceZeebeExportConfig {
    @Bean
    ZeebeExportRecordHandler processInstanceZeebeExportRecordHandler() {
        return new ProcessInstanceZeebeExportAdapter();
    }
}
