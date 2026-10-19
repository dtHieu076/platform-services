package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.fasterxml.jackson.databind.ObjectMapper;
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
  private final Map<Integer, PShardStateStore> stores = new ConcurrentHashMap<>();

  public PShardStateStoreRegistry(
      @Value("${platform.zeebe-export.pipeline.state.dir:./state}") String stateDir,
      ObjectMapper mapper,
      StateCacheConfig cacheConfig) {
    this.stateRoot = Path.of(stateDir);
    this.mapper = mapper;
    this.cacheConfig = cacheConfig;
  }

  public PShardStateStore get(int pShardId) {
    return stores.computeIfAbsent(
        pShardId, id -> PShardStateStore.open(stateRoot, id, mapper, new StateCache(cacheConfig)));
  }

  @PreDestroy
  void closeAll() {
    stores.values().forEach(PShardStateStore::close);
    LOG.info("state_stores_closed count={}", stores.size());
    stores.clear();
  }
}
