package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceTimelineUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineQueryPort;
import com.workflowplatform.core.processinstance.application.usecase.GetProcessInstanceTimelineHandler;
import com.workflowplatform.core.processinstance.infrastructure.persistence.adapter.JpaProcessInstanceTimelineAppendAdapter;
import com.workflowplatform.core.processinstance.infrastructure.persistence.adapter.JpaProcessInstanceTimelineQueryAdapter;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceTimelineEventJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceTimelineEventSpringDataRepository;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceTimelineRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceTimelineConfig {

  @Bean
  ProcessInstanceTimelineEventJpaMapper processInstanceTimelineEventJpaMapper() {
    return new ProcessInstanceTimelineEventJpaMapper();
  }

  @Bean
  ProcessInstanceTimelineAppendPort processInstanceTimelineAppendPort(
      ProcessInstanceTimelineEventSpringDataRepository repository,
      ProcessInstanceTimelineEventJpaMapper mapper) {
    return new JpaProcessInstanceTimelineAppendAdapter(repository, mapper);
  }

  @Bean
  ProcessInstanceTimelineQueryPort processInstanceTimelineQueryPort(
      ProcessInstanceTimelineEventSpringDataRepository repository,
      ProcessInstanceTimelineEventJpaMapper mapper) {
    return new JpaProcessInstanceTimelineQueryAdapter(repository, mapper);
  }

  @Bean
  GetProcessInstanceTimelineUseCase getProcessInstanceTimelineUseCase(
      ProcessInstanceTimelineQueryPort queries) {
    return new GetProcessInstanceTimelineHandler(queries);
  }

  @Bean
  ProcessInstanceTimelineRestMapper processInstanceTimelineRestMapper() {
    return new ProcessInstanceTimelineRestMapper();
  }
}
