package com.workflowplatform.core.processinstance.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.*;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.usecase.*;
import com.workflowplatform.core.processinstance.domain.policy.*;
import com.workflowplatform.core.processinstance.infrastructure.transaction.*;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Clock;
import org.springframework.context.annotation.*;

@Configuration
public class ProcessInstanceTransactionConfig {
  @Bean
  StartProcessInstanceUseCase startProcessInstanceUseCase(
      ProcessDefinitionLookupPort d,
      ZeebeProcessInstanceCommandPort z,
      ProcessInstanceRepositoryPort r,
      AuditLogPort a,
      CurrentActorPort currentActor,
      StartProcessInstancePolicy p,
      ProcessInstanceViewMapper m,
      Clock c,
      ObjectMapper objectMapper,
      ServiceProcessPermissionPort serviceProcessPermissions,
      ProcessInstanceTimelineAppendPort timeline) {
    return new TransactionalStartProcessInstanceUseCase(
        new StartProcessInstanceHandler(
            d, z, r, a, currentActor, p, m, c, objectMapper, serviceProcessPermissions, timeline));
  }

  @Bean
  ListProcessInstancesUseCase listProcessInstancesUseCase(ProcessInstanceQueryPort q) {
    return new TransactionalListProcessInstancesUseCase(new ListProcessInstancesHandler(q));
  }

  @Bean
  GetProcessInstanceByIdUseCase getProcessInstanceByIdUseCase(ProcessInstanceQueryPort q) {
    return new GetProcessInstanceByIdHandler(q);
  }

  @Bean
  GetProcessInstanceDetailUseCase getProcessInstanceDetailUseCase(ProcessInstanceQueryPort q) {
    return new TransactionalGetProcessInstanceDetailUseCase(new GetProcessInstanceDetailHandler(q));
  }

  @Bean
  GetProcessInstanceSummaryUseCase getProcessInstanceSummaryUseCase(ProcessInstanceQueryPort q) {
    return new TransactionalGetProcessInstanceSummaryUseCase(
        new GetProcessInstanceSummaryHandler(q));
  }

  @Bean
  StreamProcessInstanceBpmnUseCase streamProcessInstanceBpmnUseCase(
      ProcessInstanceRepositoryPort repo, ProcessDefinitionBpmnPort bpmn) {
    return new TransactionalStreamProcessInstanceBpmnUseCase(
        new StreamProcessInstanceBpmnHandler(repo, bpmn));
  }

  @Bean
  GetProcessInstanceHistoryUseCase getProcessInstanceHistoryUseCase(
      ProcessInstanceHistoryQueryPort q) {
    return new GetProcessInstanceHistoryHandler(q);
  }

  @Bean
  SuspendProcessInstanceUseCase suspendProcessInstanceUseCase(
      ProcessInstanceRepositoryPort r,
      AuditLogPort a,
      ProcessInstanceViewMapper m,
      ProcessInstanceTimelineAppendPort timeline,
      ClockPort clock) {
    return new TransactionalSuspendProcessInstanceUseCase(
        new SuspendProcessInstanceHandler(r, a, m, timeline, clock));
  }

  @Bean
  ResumeProcessInstanceUseCase resumeProcessInstanceUseCase(
      ProcessInstanceRepositoryPort r,
      AuditLogPort a,
      ProcessInstanceViewMapper m,
      ProcessInstanceTimelineAppendPort timeline,
      ClockPort clock) {
    return new TransactionalResumeProcessInstanceUseCase(
        new ResumeProcessInstanceHandler(r, a, m, timeline, clock));
  }

  @Bean
  TerminateProcessInstanceUseCase terminateProcessInstanceUseCase(
      ProcessInstanceRepositoryPort r,
      ZeebeProcessInstanceCommandPort z,
      AuditLogPort a,
      TerminateProcessInstancePolicy p,
      ProcessInstanceViewMapper m,
      ClockPort clock,
      ProcessInstanceTimelineAppendPort timeline) {
    return new TransactionalTerminateProcessInstanceUseCase(
        new TerminateProcessInstanceHandler(r, z, a, p, m, clock, timeline));
  }

  @Bean
  PreviewBulkTerminateProcessInstancesUseCase previewBulkTerminateProcessInstancesUseCase() {
    return new PreviewBulkTerminateProcessInstancesHandler();
  }

  @Bean
  BulkTerminateProcessInstancesUseCase bulkTerminateProcessInstancesUseCase(
      BackgroundJobPort b, BulkTerminateProcessInstancePolicy p) {
    return new TransactionalBulkTerminateProcessInstancesUseCase(
        new BulkTerminateProcessInstancesHandler(b, p));
  }

  @Bean
  UpdateProcessInstanceVariableUseCase updateProcessInstanceVariableUseCase(
      ProcessInstanceRepositoryPort r,
      ZeebeProcessInstanceCommandPort z,
      AuditLogPort a,
      VariableOverridePolicy p,
      ClockPort clock,
      ProcessInstanceTimelineAppendPort timeline) {
    return new TransactionalUpdateProcessInstanceVariableUseCase(
        new UpdateProcessInstanceVariableHandler(r, z, a, p, clock, timeline));
  }

  @Bean
  MoveProcessInstanceTokenUseCase moveProcessInstanceTokenUseCase(
      ProcessInstanceRepositoryPort r,
      ZeebeProcessInstanceModificationPort z,
      AuditLogPort a,
      TokenMovePolicy p,
      ClockPort clock,
      ProcessInstanceTimelineAppendPort timeline) {
    return new TransactionalMoveProcessInstanceTokenUseCase(
        new MoveProcessInstanceTokenHandler(r, z, a, p, clock, timeline));
  }

  @Bean
  ListBpmnTargetElementsUseCase listBpmnTargetElementsUseCase(
      ProcessDefinitionBpmnPort b, BpmnTargetElementParserPort p) {
    return new ListBpmnTargetElementsHandler(b, p);
  }
}
