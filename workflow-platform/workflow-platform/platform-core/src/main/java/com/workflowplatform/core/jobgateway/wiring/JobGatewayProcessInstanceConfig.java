package com.workflowplatform.core.jobgateway.wiring;

import com.workflowplatform.core.jobgateway.application.port.out.ProcessInstanceLookupPort;
import com.workflowplatform.core.jobgateway.infrastructure.processinstance.JpaProcessInstanceLookupAdapter;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobGatewayProcessInstanceConfig {

  @Bean
  ProcessInstanceLookupPort jobGatewayProcessInstanceLookupPort(
      ProcessInstanceSpringDataRepository repository) {
    return new JpaProcessInstanceLookupAdapter(repository);
  }
}
