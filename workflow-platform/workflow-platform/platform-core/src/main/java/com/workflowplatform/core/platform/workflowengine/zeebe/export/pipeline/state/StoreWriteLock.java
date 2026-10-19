package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;

/**
 * Lock per pShard để serialize ghi RocksDB giữa: - BatchPipeline (reducer path) - Command path
 * (suspend/resume/terminate)
 *
 * <p>RocksDB tự thread-safe cho từng operation, nhưng read-modify-write ở tầng ứng dụng cần lock để
 * tránh lost update.
 */
@Component
public class StoreWriteLock {

  private final ConcurrentMap<Integer, ReentrantLock> locks = new ConcurrentHashMap<>();

  public ReentrantLock forShard(int pShardId) {
    return locks.computeIfAbsent(pShardId, k -> new ReentrantLock(true));
  }
}
