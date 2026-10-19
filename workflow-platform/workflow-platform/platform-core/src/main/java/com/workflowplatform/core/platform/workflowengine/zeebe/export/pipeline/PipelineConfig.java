package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure.BackpressureConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch.BatchConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.ResizeCoordinator;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelineBatchWriter;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.TimelineWorker;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsCoalescingQueue;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsWorker;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.PShardStateStoreRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.Reducer;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.ReducerRegistry;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state.StateCacheConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.FileChannelWriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.ShardedWriteAheadLog;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal.WalRecoveryService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
  WalConfig.class,
  PartitionConfig.class,
  BatchConfig.class,
  BackpressureConfig.class,
  StateCacheConfig.class
})
public class PipelineConfig {

  private static final Logger LOG = LoggerFactory.getLogger(PipelineConfig.class);

  // ============================================================
  // WAL — sharded per pShard
  // ============================================================

  @Bean(destroyMethod = "close")
  @ConditionalOnMissingBean(ShardedWriteAheadLog.class)
  ShardedWriteAheadLog shardedWriteAheadLog(
      WalConfig config, PartitionConfig partitionConfig, PShardStateStoreRegistry stateStores) {
    Map<Integer, FileChannelWriteAheadLog> shards = new HashMap<>();
    int pCount = partitionConfig.physicalShardCount();
    for (int p = 0; p < pCount; p++) {
      final int shardId = p;
      Path shardDir = config.dir().resolve("pShard-" + p);
      WalConfig shardConfig =
          new WalConfig(
              shardDir,
              config.segmentSizeMb(),
              config.fsyncPolicy(),
              config.fsyncIntervalMs(),
              config.retentionHours(),
              config.recoveryScanTimeoutMs(),
              config.maxOpenSegments(),
              config.coalesceQueueCapacity(),
              config.coalesceMaxBatch(),
              config.coalesceWindowMicros());
      WalRecoveryService recovery = new WalRecoveryService(shardConfig);
      FileChannelWriteAheadLog shardWal =
          new FileChannelWriteAheadLog(
              shardConfig,
              recovery,
              () ->
                  stateStores.get(shardId).allCheckpoints().values().stream()
                      .mapToLong(Long::longValue)
                      .min()
                      .orElse(0L));
      shards.put(p, shardWal);
    }
    LOG.info("sharded_wal_created pShardCount={}", pCount);
    return new ShardedWriteAheadLog(shards);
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
  // REDUCER
  // ============================================================

  @Bean
  @ConditionalOnMissingBean
  ReducerRegistry reducerRegistry(List<Reducer> reducers) {
    LOG.info("reducer_registry_initialized reducerCount={}", reducers.size());
    return new ReducerRegistry(reducers);
  }

  @Bean
  @ConditionalOnMissingBean
  TimelineWorker timelineWorker(
      PShardStateStoreRegistry stateStores,
      PartitionConfig partitionConfig,
      TimelineBatchWriter writer) {
    LOG.info("timeline_worker_initialized");
    return new TimelineWorker(stateStores, partitionConfig, writer);
  }

  @Bean
  @ConditionalOnMissingBean
  WsWorker wsWorker(WsCoalescingQueue queue, UiRealtimePublisher publisher) {
    LOG.info("ws_worker_initialized");
    return new WsWorker(queue, publisher);
  }
}
