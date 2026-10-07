package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.infrastructure.zeebe.*;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowInstanceCommandPort;
import org.springframework.context.annotation.*;

@Configuration
public class ProcessInstanceZeebeConfig {
  @Bean
  ZeebeProcessInstanceCommandPort zeebeProcessInstanceCommandPort(
      WorkflowInstanceCommandPort workflowInstanceCommandPort) {
    return new ZeebeProcessInstanceCommandAdapter(workflowInstanceCommandPort);
  }

  @Bean
  ZeebeProcessInstanceModificationPort zeebeProcessInstanceModificationPort() {
    return new ZeebeProcessInstanceModificationAdapter();
  }
}
