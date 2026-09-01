package com.workflowplatform.core.processinstance.wiring;

import com.workflowplatform.core.processinstance.application.port.out.*; import com.workflowplatform.core.processinstance.infrastructure.integration.*; import org.springframework.context.annotation.*;

@Configuration public class ProcessInstanceIntegrationConfig {
 @Bean ProcessDefinitionLookupPort processDefinitionLookupPort(){return new ProcessDefinitionLookupAdapter();} @Bean ProcessDefinitionBpmnPort processDefinitionBpmnPort(){return new ProcessDefinitionBpmnAdapter();} @Bean BackgroundJobPort processInstanceBackgroundJobPort(){return new BackgroundJobAdapter();} @Bean JobQueryPort jobQueryPort(){return new JobQueryAdapter();} @Bean IncidentQueryPort incidentQueryPort(){return new IncidentQueryAdapter();} @Bean AuditLogPort processInstanceAuditLogPort(){return new AuditLogAdapter();} @Bean ScopeAuthorizationPort processInstanceScopeAuthorizationPort(){return new ScopeAuthorizationAdapter();} @Bean EnvironmentResolverPort processInstanceEnvironmentResolverPort(){return new EnvironmentResolverAdapter();} @Bean CurrentActorPort processInstanceCurrentActorPort(){return new CurrentActorAdapter();} @Bean CurrentServicePrincipalPort processInstanceCurrentServicePrincipalPort(){return new CurrentServicePrincipalAdapter();}
}
