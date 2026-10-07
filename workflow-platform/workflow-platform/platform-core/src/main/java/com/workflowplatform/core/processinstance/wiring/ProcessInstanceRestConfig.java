package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceDetailRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceHistoryRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceResponseRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceSummaryRestMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceRestConfig {

  @Bean
  ProcessInstanceRestMapper processInstanceRestMapper() {
    return new ProcessInstanceRestMapper();
  }

  @Bean
  ProcessInstanceDetailRestMapper processInstanceDetailRestMapper() {
    return new ProcessInstanceDetailRestMapper();
  }

  @Bean
  ProcessInstanceSummaryRestMapper processInstanceSummaryRestMapper() {
    return new ProcessInstanceSummaryRestMapper();
  }

  @Bean
  ProcessInstanceHistoryRestMapper processInstanceHistoryRestMapper() {
    return new ProcessInstanceHistoryRestMapper();
  }

  @Bean
  ProcessInstanceResponseRestMapper processInstanceResponseRestMapper() {
    return new ProcessInstanceResponseRestMapper();
  }
}
