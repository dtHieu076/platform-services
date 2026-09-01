package com.workflowplatform.core.incident.wiring;

import com.workflowplatform.core.incident.application.mapper.*;
import com.workflowplatform.core.incident.domain.policy.*;
import org.springframework.context.annotation.*;
import java.time.Clock;

@Configuration public class IncidentUseCaseConfig {
 @Bean Clock incidentClock(){return Clock.systemUTC();}
 @Bean IncidentViewMapper incidentViewMapper(){return new IncidentViewMapper();} @Bean IncidentCommentViewMapper incidentCommentViewMapper(){return new IncidentCommentViewMapper();} @Bean RelatedJobViewMapper relatedJobViewMapper(){return new RelatedJobViewMapper();} @Bean BulkRetryIncidentViewMapper bulkRetryIncidentViewMapper(){return new BulkRetryIncidentViewMapper();}
 @Bean IncidentRetryPolicy incidentRetryPolicy(){return new IncidentRetryPolicy();} @Bean IncidentBulkRetryPolicy incidentBulkRetryPolicy(){return new IncidentBulkRetryPolicy();} @Bean IncidentResolvePolicy incidentResolvePolicy(){return new IncidentResolvePolicy();} @Bean IncidentCommentPolicy incidentCommentPolicy(){return new IncidentCommentPolicy();} @Bean IncidentScopePolicy incidentScopePolicy(){return new IncidentScopePolicy();} @Bean IncidentStateTransitionPolicy incidentStateTransitionPolicy(){return new IncidentStateTransitionPolicy();}
}
