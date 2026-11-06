package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition.PartitionConfig;

import jakarta.annotation.PreDestroy;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PShardStateStoreRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(PShardStateStoreRegistry.class);

    private final Path stateRoot;
    private final ObjectMapper mapper;
    private final StateCacheConfig cacheConfig;
    private final PartitionConfig partitionConfig;
    private final Map<Integer, PShardStateStore> stores = new ConcurrentHashMap<>();

    public PShardStateStoreRegistry(
            @Value("${platform.zeebe-export.pipeline.state.dir:./state}") String stateDir,
            ObjectMapper mapper,
            StateCacheConfig cacheConfig,
            PartitionConfig partitionConfig) {
        this.stateRoot = Path.of(stateDir);
        this.mapper = mapper;
        this.cacheConfig = cacheConfig;
        this.partitionConfig = partitionConfig;
    }

    public PShardStateStore get(int pShardId) {
        return stores.computeIfAbsent(
                pShardId,
                id -> {
                    StateCache perShardCache = new StateCache(
                            cacheConfig,
                            cacheConfig.maxWeightBytesPerShard(partitionConfig.physicalShardCount()),
                            cacheConfig.maxSizeEntriesPerShard(partitionConfig.physicalShardCount()));
                    return PShardStateStore.open(stateRoot, id, mapper, perShardCache);
                });
    }

    @PreDestroy
    void closeAll() {
        stores.values().forEach(PShardStateStore::close);
        LOG.info("state_stores_closed count={}", stores.size());
        stores.clear();
    }
}
