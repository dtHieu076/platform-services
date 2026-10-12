package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.QueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.ProcessZeebeExportedRecordService;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.worker.ZeebeExportRecordWorker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerConfig {

  @Bean(initMethod = "start", destroyMethod = "stop")
  ZeebeExportRecordWorker zeebeExportRecordWorker(
      QueuePort queue, ProcessZeebeExportedRecordService processor) {
    return new ZeebeExportRecordWorker(queue, processor);
  }
}
