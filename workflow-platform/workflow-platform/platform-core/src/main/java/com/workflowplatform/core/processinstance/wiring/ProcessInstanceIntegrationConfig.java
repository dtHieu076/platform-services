package com.workflowplatform.core.processinstance.wiring;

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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessInstanceIntegrationConfig {

    @Bean
    ProcessDefinitionLookupPort processInstanceProcessDefinitionLookupPort() {
        return new ProcessDefinitionLookupAdapter();
    }

    @Bean
    ProcessDefinitionBpmnPort processInstanceProcessDefinitionBpmnPort() {
        return new ProcessDefinitionBpmnAdapter();
    }

    @Bean
    BackgroundJobPort processInstanceBackgroundJobPort() {
        return new BackgroundJobAdapter();
    }

    @Bean
    JobQueryPort processInstanceJobQueryPort() {
        return new JobQueryAdapter();
    }

    @Bean
    IncidentQueryPort processInstanceIncidentQueryPort() {
        return new IncidentQueryAdapter();
    }

    @Bean
    AuditLogPort processInstanceAuditLogPort() {
        return new AuditLogAdapter();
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
    CurrentActorPort processInstanceCurrentActorPort() {
        return new CurrentActorAdapter();
    }

    @Bean
    CurrentServicePrincipalPort processInstanceCurrentServicePrincipalPort() {
        return new CurrentServicePrincipalAdapter();
    }
}