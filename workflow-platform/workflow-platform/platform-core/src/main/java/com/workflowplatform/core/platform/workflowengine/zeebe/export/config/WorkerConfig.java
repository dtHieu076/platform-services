package com.workflowplatform.core.platform.workflowengine.zeebe.export.config;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.VirtualShard;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình các bean nền tảng của pipeline. BatchConfig và PartitionConfig được bind tự động từ YAML
 * qua @ConfigurationProperties — không tạo thủ công.
 */
@Configuration
public class WorkerConfig {

  /** Tạo map vShardId → VirtualShard. Số lượng vShard cố định 1024. */
  @Bean
  Map<Integer, VirtualShard> virtualShards(PartitionConfig config) {
    Map<Integer, VirtualShard> map = new LinkedHashMap<>();
    for (int i = 0; i < config.virtualShardCount(); i++) {
      map.put(i, new VirtualShard(i, config.queueCapacityPerVShard()));
    }
    return Map.copyOf(map);
  }
}
