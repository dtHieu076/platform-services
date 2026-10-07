package com.workflowplatform.core.processinstance.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.application.port.in.*;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.usecase.*;
import com.workflowplatform.core.processinstance.infrastructure.zeebeexport.ProcessInstanceZeebeExportAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceZeebeExportConfig {

  @Bean
  SyncProcessInstanceRecordUseCase syncProcessInstanceRecordUseCase(
      ProcessInstanceRepositoryPort instances) {
    return new SyncProcessInstanceRecordHandler(instances);
  }

  @Bean
  SyncProcessInstanceElementRecordUseCase syncProcessInstanceElementRecordUseCase(
      ProcessInstanceElementRepositoryPort elements) {
    return new SyncProcessInstanceElementRecordHandler(elements);
  }

  @Bean
  SyncProcessInstanceVariableRecordUseCase syncProcessInstanceVariableRecordUseCase(
      ProcessInstanceVariableRepositoryPort variables) {
    return new SyncProcessInstanceVariableRecordHandler(variables);
  }

  @Bean
  ZeebeExportRecordHandler processInstanceZeebeExportRecordHandler(
      ProcessInstanceRepositoryPort instances,
      SyncProcessInstanceRecordUseCase instanceSync,
      SyncProcessInstanceElementRecordUseCase elementSync,
      SyncProcessInstanceVariableRecordUseCase variableSync,
      ObjectMapper objectMapper,
      ProcessInstanceTimelineAppendPort timeline) {
    return new ProcessInstanceZeebeExportAdapter(
        instances, instanceSync, elementSync, variableSync, objectMapper, timeline);
  }
}
