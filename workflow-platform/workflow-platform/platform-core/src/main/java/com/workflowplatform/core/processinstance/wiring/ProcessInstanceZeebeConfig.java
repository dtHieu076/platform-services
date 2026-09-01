package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.out.*; import com.workflowplatform.core.processinstance.infrastructure.zeebe.*; import org.springframework.context.annotation.*;

@Configuration public class ProcessInstanceZeebeConfig { @Bean ZeebeProcessInstanceCommandPort zeebeProcessInstanceCommandPort(){return new ZeebeProcessInstanceCommandAdapter();} @Bean ZeebeProcessInstanceModificationPort zeebeProcessInstanceModificationPort(){return new ZeebeProcessInstanceModificationAdapter();} }
