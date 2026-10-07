package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserSpringDataRepository;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.adapter.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.*;
import org.springframework.context.annotation.*;

@Configuration
public class ProcessInstancePersistenceConfig {

  // ----------------------------------------------------------------
  // Mappers
  // ----------------------------------------------------------------

  @Bean
  ProcessInstanceJpaMapper processInstanceJpaMapper() {
    return new ProcessInstanceJpaMapper();
  }

  @Bean
  ProcessInstanceElementJpaMapper processInstanceElementJpaMapper() {
    return new ProcessInstanceElementJpaMapper();
  }

  @Bean
  ProcessInstanceVariableJpaMapper processInstanceVariableJpaMapper() {
    return new ProcessInstanceVariableJpaMapper();
  }

  @Bean
  InstanceTokenMoveJpaMapper instanceTokenMoveJpaMapper() {
    return new InstanceTokenMoveJpaMapper();
  }

  // ----------------------------------------------------------------
  // Adapters
  // ----------------------------------------------------------------

  @Bean
  ProcessInstanceRepositoryPort processInstanceRepositoryPort(
      ProcessInstanceSpringDataRepository r, ProcessInstanceJpaMapper m) {
    return new JpaProcessInstanceRepositoryAdapter(r, m);
  }

  @Bean
  ProcessInstanceElementRepositoryPort processInstanceElementRepositoryPort(
      ProcessInstanceElementSpringDataRepository r, ProcessInstanceElementJpaMapper m) {
    return new JpaProcessInstanceElementRepositoryAdapter(r, m);
  }

  @Bean
  ProcessInstanceVariableRepositoryPort processInstanceVariableRepositoryPort(
      ProcessInstanceVariableSpringDataRepository r, ProcessInstanceVariableJpaMapper m) {
    return new JpaProcessInstanceVariableRepositoryAdapter(r, m);
  }

  @Bean
  InstanceTokenMoveRepositoryPort instanceTokenMoveRepositoryPort() {
    return new JpaInstanceTokenMoveRepositoryAdapter();
  }

  // ----------------------------------------------------------------
  // Query ports
  // ----------------------------------------------------------------

  @Bean
  ProcessInstanceQueryPort processInstanceQueryPort(
      ProcessInstanceSpringDataRepository repo,
      IncidentQueryPort incidents,
      JobQueryPort jobs,
      ProcessDefinitionSpringDataRepository processDefinitions,
      UserSpringDataRepository users,
      ServiceSpringDataRepository services,
      ProcessInstanceElementRepositoryPort elements,
      ProcessInstanceVariableRepositoryPort variables) {
    return new JpaProcessInstanceQueryAdapter(
        repo, incidents, jobs, processDefinitions, users, services, elements, variables);
  }

  @Bean
  ProcessInstanceHistoryQueryPort processInstanceHistoryQueryPort(
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceElementSpringDataRepository elements,
      ProcessInstanceVariableSpringDataRepository variables,
      JobSpringDataRepository jobs,
      IncidentSpringDataRepository incidents,
      ProcessDefinitionSpringDataRepository processDefinitions) {
    return new JpaProcessInstanceHistoryQueryAdapter(
        instances, elements, variables, jobs, incidents, processDefinitions);
  }
}
