package com.workflowplatform.core.incident.wiring;

import com.workflowplatform.core.incident.infrastructure.zeebeexport.IncidentZeebeExportAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IncidentZeebeExportConfig {
    @Bean
    ZeebeExportRecordHandler incidentZeebeExportRecordHandler() {
        return new IncidentZeebeExportAdapter();
    }
}
