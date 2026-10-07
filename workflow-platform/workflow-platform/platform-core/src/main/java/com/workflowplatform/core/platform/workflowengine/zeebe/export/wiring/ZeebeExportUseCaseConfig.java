package com.workflowplatform.core.platform.workflowengine.zeebe.export.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.mapper.ZeebeExportedRecordMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.IngestZeebeRecordBatchUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.ProcessZeebeExportedRecordUseCase;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDeadLetterPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDedupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportDispatcherPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportQueuePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase.IngestZeebeRecordBatchHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.usecase.ProcessZeebeExportedRecordHandler;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportDedupPolicy;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportRecordTypePolicy;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.policy.ZeebeExportSignaturePolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeebeExportUseCaseConfig {
  @Bean
  ZeebeExportedRecordMapper zeebeExportedRecordMapper() {
    return new ZeebeExportedRecordMapper();
  }

  @Bean
  ZeebeExportSignaturePolicy zeebeExportSignaturePolicy() {
    return new ZeebeExportSignaturePolicy();
  }

  @Bean
  ZeebeExportRecordTypePolicy zeebeExportRecordTypePolicy() {
    return new ZeebeExportRecordTypePolicy();
  }

  @Bean
  ZeebeExportDedupPolicy zeebeExportDedupPolicy() {
    return new ZeebeExportDedupPolicy();
  }

  @Bean
  IngestZeebeRecordBatchUseCase ingestZeebeRecordBatchUseCase(
      ObjectMapper objectMapper,
      ZeebeExportSignaturePort signaturePort,
      ZeebeExportSignaturePolicy signaturePolicy,
      ZeebeExportedRecordMapper mapper,
      ZeebeExportQueuePort queue) {
    return new IngestZeebeRecordBatchHandler(
        objectMapper, signaturePort, signaturePolicy, mapper, queue);
  }

  @Bean
  ProcessZeebeExportedRecordUseCase processZeebeExportedRecordUseCase(
      ZeebeExportRecordTypePolicy policy,
      ZeebeExportDedupPort dedup,
      ZeebeExportDispatcherPort dispatcher,
      ZeebeExportDeadLetterPort deadLetter) {
    return new ProcessZeebeExportedRecordHandler(policy, dedup, dispatcher, deadLetter);
  }
}
