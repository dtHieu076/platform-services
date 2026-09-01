package com.workflowplatform.core.platform.workflowengine.configuration;

import com.workflowplatform.core.platform.workflowengine.zeebe.capability.ZeebeWorkflowEngineAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.deployment.ZeebeWorkflowDeploymentAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import com.workflowplatform.core.platform.workflowengine.zeebe.instance.ZeebeWorkflowInstanceAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.instance.ZeebeWorkflowVariableAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.message.ZeebeWorkflowMessageAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.support.ZeebeEngineSupport;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowDeploymentPort;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowEnginePort;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowInstanceCommandPort;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowVariablePort;
import io.camunda.zeebe.client.ZeebeClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        name = "workflow.engine.type",
        havingValue = "zeebe",
        matchIfMissing = true)
public class WorkflowEngineAdapterConfig {

    @Bean
    @ConditionalOnMissingBean
    ZeebeExceptionTranslator zeebeExceptionTranslator() {
        return new ZeebeExceptionTranslator(ZeebeEngineSupport.ENGINE_ID);
    }

    @Bean
    @ConditionalOnMissingBean(WorkflowEnginePort.class)
    WorkflowEnginePort workflowEngineDescriptorPort() {
        return new ZeebeWorkflowEngineAdapter();
    }

    @Bean
    @ConditionalOnMissingBean(WorkflowDeploymentPort.class)
    WorkflowDeploymentPort workflowDeploymentPort(
            ZeebeClient client,
            ZeebeExceptionTranslator exceptions) {
        return new ZeebeWorkflowDeploymentAdapter(client, exceptions);
    }

    @Bean
    @ConditionalOnMissingBean(WorkflowInstanceCommandPort.class)
    WorkflowInstanceCommandPort workflowInstanceCommandPort(
            ZeebeClient client,
            ZeebeExceptionTranslator exceptions) {
        return new ZeebeWorkflowInstanceAdapter(client, exceptions);
    }

    @Bean
    @ConditionalOnMissingBean(WorkflowVariablePort.class)
    WorkflowVariablePort workflowVariablePort(
            ZeebeClient client,
            ZeebeExceptionTranslator exceptions) {
        return new ZeebeWorkflowVariableAdapter(client, exceptions);
    }

    @Bean
    @ConditionalOnMissingBean(WorkflowMessagePort.class)
    WorkflowMessagePort workflowMessagePort(
            ZeebeClient client,
            ZeebeExceptionTranslator exceptions) {
        return new ZeebeWorkflowMessageAdapter(client, exceptions);
    }
}
