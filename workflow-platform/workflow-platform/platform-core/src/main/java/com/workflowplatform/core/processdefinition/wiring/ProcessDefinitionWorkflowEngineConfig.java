package com.workflowplatform.core.processdefinition.wiring;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionDeploymentPort;
import com.workflowplatform.core.processdefinition.infrastructure.workflowengine.WorkflowEngineProcessDefinitionAdapter;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowDeploymentPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessDefinitionWorkflowEngineConfig {

    @Bean
    ProcessDefinitionDeploymentPort processDefinitionDeploymentPort(
            WorkflowDeploymentPort workflowDeploymentPort) {
        return new WorkflowEngineProcessDefinitionAdapter(workflowDeploymentPort);
    }
}
