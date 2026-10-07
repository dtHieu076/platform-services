package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.worker.ZeebeExportRecordWorker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportWorkerConfig {

  @Bean(initMethod = "start", destroyMethod = "stop")
  ZeebeExportRecordWorker zeebeExportRecordWorker(
      ZeebeExportQueuePort queue, ProcessZeebeExportedRecordUseCase processor) {

    return new ZeebeExportRecordWorker(queue, processor);
  }
}
