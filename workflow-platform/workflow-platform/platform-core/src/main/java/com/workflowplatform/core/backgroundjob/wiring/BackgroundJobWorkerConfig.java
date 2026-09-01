package com.workflowplatform.core.backgroundjob.wiring;

import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase; import com.workflowplatform.core.backgroundjob.application.port.out.*; import com.workflowplatform.core.backgroundjob.infrastructure.worker.*; import org.springframework.context.annotation.*; import java.util.List;

@Configuration public class BackgroundJobWorkerConfig {
 @Bean BulkRetryWorker bulkRetryWorker(BackgroundJobLifecycleUseCase l, IncidentBulkRetryExecutorPort e){return new BulkRetryWorker(l,e);} @Bean BulkTerminateWorker bulkTerminateWorker(BackgroundJobLifecycleUseCase l, ProcessInstanceBulkTerminateExecutorPort e){return new BulkTerminateWorker(l,e);} @Bean ConfigRestoreWorker configRestoreWorker(BackgroundJobLifecycleUseCase l, ConfigRestoreExecutorPort e){return new ConfigRestoreWorker(l,e);} @Bean InstanceMigrateWorker instanceMigrateWorker(BackgroundJobLifecycleUseCase l, InstanceMigrationExecutorPort e){return new InstanceMigrateWorker(l,e);} @Bean ReportExportWorker reportExportWorker(BackgroundJobLifecycleUseCase l, ReportExportExecutorPort e){return new ReportExportWorker(l,e);} @Bean BackgroundJobWorkerDispatcher backgroundJobWorkerDispatcher(List<BackgroundJobWorker> workers){return new BackgroundJobWorkerDispatcher(workers);}
}
