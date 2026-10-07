package com.workflowplatform.core.usertask.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import com.workflowplatform.core.usertask.infrastructure.persistence.repository.UserTaskSpringDataRepository;
import com.workflowplatform.core.usertask.infrastructure.zeebeexport.UserTaskZeebeExportAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTaskZeebeExportConfig {

  @Bean
  ZeebeExportRecordHandler userTaskZeebeExportRecordHandler(
      UserTaskSpringDataRepository tasks,
      ProcessInstanceSpringDataRepository instances,
      ObjectMapper objectMapper,
      ProcessInstanceTimelineAppendPort timeline) {
    return new UserTaskZeebeExportAdapter(tasks, instances, objectMapper, timeline);
  }
}
