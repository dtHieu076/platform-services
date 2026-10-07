package com.workflowplatform.core.incident.wiring;

import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.incident.infrastructure.zeebeexport.IncidentZeebeExportAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IncidentZeebeExportConfig {

  @Bean
  ZeebeExportRecordHandler incidentZeebeExportRecordHandler(
      IncidentSpringDataRepository incidents,
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceTimelineAppendPort timeline) {
    return new IncidentZeebeExportAdapter(incidents, instances, timeline);
  }
}
