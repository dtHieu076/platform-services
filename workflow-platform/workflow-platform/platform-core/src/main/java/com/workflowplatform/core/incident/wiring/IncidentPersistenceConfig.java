package com.workflowplatform.core.incident.wiring;

import com.workflowplatform.core.incident.application.port.out.*; import com.workflowplatform.core.incident.infrastructure.persistence.adapter.*; import com.workflowplatform.core.incident.infrastructure.persistence.mapper.*; import com.workflowplatform.core.incident.infrastructure.persistence.repository.*; import org.springframework.context.annotation.*;

@Configuration public class IncidentPersistenceConfig {
 @Bean IncidentJpaMapper incidentJpaMapper(){return new IncidentJpaMapper();} @Bean IncidentCommentJpaMapper incidentCommentJpaMapper(){return new IncidentCommentJpaMapper();}
 @Bean IncidentRepositoryPort incidentRepositoryPort(IncidentSpringDataRepository r, IncidentJpaMapper m, ProcessInstanceLookupPort pi){return new JpaIncidentRepositoryAdapter(r,m,pi);} @Bean IncidentCommentRepositoryPort incidentCommentRepositoryPort(IncidentCommentSpringDataRepository r, IncidentCommentJpaMapper m){return new JpaIncidentCommentRepositoryAdapter(r,m);}
 @Bean IncidentCommentQueryPort incidentCommentQueryPort(IncidentCommentSpringDataRepository r, IdentityLookupPort i){return new JpaIncidentCommentQueryAdapter(r,i);} @Bean IncidentQueryPort incidentQueryPort(IncidentSpringDataRepository r, IncidentCommentQueryPort c, ProcessDefinitionLookupPort d, TopicLookupPort t, JobLookupPort j, IdentityLookupPort i, ProcessInstanceLookupPort pi){return new JpaIncidentQueryAdapter(r,c,d,t,j,i,pi);}
}
