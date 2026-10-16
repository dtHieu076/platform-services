package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.HandlerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter.ValueTypeDispatcher;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.CheckpointService;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.recovery.PartitionCheckpoint;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.MmapWriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalRecoveryService;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WriteAheadLog;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wire tất cả bean của pipeline.
 *
 * <p><b>Bean graph:</b>
 *
 * <pre>
 *   WalConfig (properties)
 *       ↓
 *   WalRecoveryService ───┐
 *                         ↓
 *                    MmapWriteAheadLog (WriteAheadLog)
 *                         ↓
 *   PartitionConfig ─→ ResizeCoordinator
 *   BatchConfig ─→ BatchProcessingService
 *   BackpressureConfig ─→ BackpressureGate
 *   PipelineMetrics ─→ BatchProcessingService
 *   CheckpointService ─→ BatchProcessingService
 *   HandlerRegistry ─→ BatchProcessingService
 *   DedupPort ─→ BatchProcessingService
 *   DeadLetterPort ─→ BatchProcessingService
 *   UnitOfWorkPort ─→ BatchProcessingService
 *                         ↓
 *                    BatchPipelineLifecycle
 * </pre>
 */
@Configuration
@EnableConfigurationProperties({
  WalConfig.class,
  PartitionConfig.class,
  BatchConfig.class,
  BackpressureConfig.class
})
public class PipelineConfig {

  // ============================================================
  // WAL
  // ============================================================

  @Bean
  @ConditionalOnMissingBean
  WalRecoveryService walRecoveryService(WalConfig config) {
    return new WalRecoveryService(config);
  }

  @Bean(destroyMethod = "close")
  @ConditionalOnMissingBean(WriteAheadLog.class)
  WriteAheadLog writeAheadLog(
      WalConfig config, WalRecoveryService recoveryService, CheckpointService checkpointService) {
    return new MmapWriteAheadLog(
        config,
        recoveryService,
        () ->
            checkpointService.snapshot().values().stream()
                .mapToLong(PartitionCheckpoint::lastWalSequence)
                .min()
                .orElse(0L));
  }

  // ============================================================
  // PARTITION
  // ============================================================

  @Bean
  @ConditionalOnMissingBean
  ResizeCoordinator resizeCoordinator(PartitionConfig config) {
    return new ResizeCoordinator(config);
  }

  // ============================================================
  // DISPATCHER (thay thế DispatcherConfig cũ)
  // ============================================================

  @Bean
  @ConditionalOnMissingBean
  HandlerRegistry handlerRegistry(
      java.util.List<
              com.workflowplatform.core.platform.workflowengine.zeebe.export.integration
                  .ZeebeExportRecordHandler>
          handlers) {
    return new HandlerRegistry(handlers);
  }

  @Bean
  @ConditionalOnMissingBean
  com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.DispatcherPort
      dispatcherPort(HandlerRegistry registry) {
    return new ValueTypeDispatcher(registry);
  }

  // ============================================================
  // BATCH PROCESSING (đã @Service, không cần bean thủ công)
  // ============================================================
  // BatchProcessingService đã được annotate @Service.
  // BatchPipelineLifecycle đã được annotate @Component.

  // ============================================================
  // BACKPRESSURE
  // ============================================================

  // BackpressureGate đã @Component.

  // ============================================================
  // OBSERVABILITY
  // ============================================================

  // PipelineMetrics đã @Component.
  // WalMetrics đã @Component.
}
