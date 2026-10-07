package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceProcessPermissionSpringDataRepository;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionVersionRepositoryPort;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.AuditLogPort;
import com.workflowplatform.core.processinstance.application.port.out.BackgroundJobPort;
import com.workflowplatform.core.processinstance.application.port.out.CurrentActorPort;
import com.workflowplatform.core.processinstance.application.port.out.CurrentServicePrincipalPort;
import com.workflowplatform.core.processinstance.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.processinstance.application.port.out.IncidentQueryPort;
import com.workflowplatform.core.processinstance.application.port.out.JobQueryPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionBpmnPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processinstance.application.port.out.ScopeAuthorizationPort;
import com.workflowplatform.core.processinstance.application.port.out.ServiceProcessPermissionPort;
import com.workflowplatform.core.processinstance.infrastructure.integration.AuditLogAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.BackgroundJobAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.CurrentActorAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.CurrentServicePrincipalAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.EnvironmentResolverAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.IncidentQueryAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.JobQueryAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.ProcessDefinitionBpmnAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.ProcessDefinitionLookupAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.ScopeAuthorizationAdapter;
import com.workflowplatform.core.processinstance.infrastructure.integration.ServiceProcessPermissionAdapter;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceIntegrationConfig {

  @Bean
  BackgroundJobPort processInstanceBackgroundJobPort() {
    return new BackgroundJobAdapter();
  }

  @Bean
  ProcessDefinitionLookupPort processInstanceProcessDefinitionLookupPort(
      ProcessDefinitionSpringDataRepository processDefinitionRepository) {
    return new ProcessDefinitionLookupAdapter(processDefinitionRepository);
  }

  @Bean
  AuditLogPort processInstanceAuditLogPort(AuditLogWriter auditLogWriter) {
    return new AuditLogAdapter(auditLogWriter);
  }

  @Bean
  CurrentActorPort processInstanceCurrentActorPort(ActorContextPort actorContext) {
    return new CurrentActorAdapter(actorContext);
  }

  @Bean
  JobQueryPort processInstanceJobQueryPort(JobSpringDataRepository repository) {
    return new JobQueryAdapter(repository);
  }

  @Bean
  IncidentQueryPort processInstanceIncidentQueryPort(IncidentSpringDataRepository repository) {
    return new IncidentQueryAdapter(repository);
  }

  @Bean
  ProcessDefinitionBpmnPort processInstanceProcessDefinitionBpmnPort(
      ProcessDefinitionVersionRepositoryPort versions) {
    return new ProcessDefinitionBpmnAdapter(versions);
  }

  @Bean
  ScopeAuthorizationPort processInstanceScopeAuthorizationPort() {
    return new ScopeAuthorizationAdapter();
  }

  @Bean
  EnvironmentResolverPort processInstanceEnvironmentResolverPort() {
    return new EnvironmentResolverAdapter();
  }

  @Bean
  CurrentServicePrincipalPort processInstanceCurrentServicePrincipalPort() {
    return new CurrentServicePrincipalAdapter();
  }

  @Bean
  ServiceProcessPermissionPort processInstanceServiceProcessPermissionPort(
      ServiceProcessPermissionSpringDataRepository repository) {
    return new ServiceProcessPermissionAdapter(repository);
  }
}
