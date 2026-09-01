package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.backgroundjob.application.port.out.*; import com.workflowplatform.core.backgroundjob.infrastructure.integration.*; import org.springframework.context.annotation.*;

@Configuration public class BackgroundJobIntegrationConfig {
 @Bean BackgroundJobAuditPort backgroundJobAuditPort(){return new BackgroundJobAuditAdapter();} @Bean CurrentActorEmailPort currentActorEmailPort(){return new CurrentActorEmailAdapter();} @Bean IncidentBulkRetryExecutorPort incidentBulkRetryExecutorPort(){return new IncidentBulkRetryExecutorAdapter();} @Bean ProcessInstanceBulkTerminateExecutorPort processInstanceBulkTerminateExecutorPort(){return new ProcessInstanceBulkTerminateExecutorAdapter();} @Bean ConfigRestoreExecutorPort configRestoreExecutorPort(){return new ConfigRestoreExecutorAdapter();} @Bean InstanceMigrationExecutorPort instanceMigrationExecutorPort(){return new InstanceMigrationExecutorAdapter();} @Bean ReportExportExecutorPort reportExportExecutorPort(){return new ReportExportExecutorAdapter();}
}
