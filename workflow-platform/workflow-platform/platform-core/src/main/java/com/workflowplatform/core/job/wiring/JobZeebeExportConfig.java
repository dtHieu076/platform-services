package com.workflowplatform.core.job.wiring;

import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.job.infrastructure.zeebeexport.JobZeebeExportAdapter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportRecordHandler;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobZeebeExportConfig {

  @Bean
  ZeebeExportRecordHandler jobZeebeExportRecordHandler(
      JobSpringDataRepository jobs,
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceTimelineAppendPort timeline,
      WorkerRegistryPort workerRegistry) {
    return new JobZeebeExportAdapter(jobs, instances, timeline, workerRegistry);
  }
}
