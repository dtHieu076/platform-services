package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.batch;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình batch processing.
 *
 * <p>Các tham số runtime có thể thay đổi qua atomic references (không cần restart) — nhưng thay đổi
 * không ảnh hưởng correctness vì batch chỉ là đơn vị amortization, không phải đơn vị correctness.
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.batch")
public class BatchConfig {

  private final AtomicInteger size = new AtomicInteger(100);
  private final AtomicLong lingerMs = new AtomicLong(5L);
  private final AtomicLong maxBatchBytes = new AtomicLong(262_144L); // 256 KB
  private final AtomicInteger checkpointIntervalBatches = new AtomicInteger(10);

  public BatchConfig() {
    // defaults
  }

  public int size() {
    return size.get();
  }

  public void setSize(int v) {
    if (v <= 0 || v > 10_000) {
      throw new IllegalArgumentException("batch size must be in (0, 10000]");
    }
    size.set(v);
  }

  public long lingerMs() {
    return lingerMs.get();
  }

  public void setLingerMs(long v) {
    if (v < 0 || v > 1000) {
      throw new IllegalArgumentException("linger must be in [0, 1000] ms");
    }
    lingerMs.set(v);
  }

  public long maxBatchBytes() {
    return maxBatchBytes.get();
  }

  public void setMaxBatchBytes(long v) {
    if (v < 1024 || v > 16 * 1024 * 1024) {
      throw new IllegalArgumentException("max batch bytes must be in [1KB, 16MB]");
    }
    maxBatchBytes.set(v);
  }

  public int checkpointIntervalBatches() {
    return checkpointIntervalBatches.get();
  }

  public void setCheckpointIntervalBatches(int v) {
    if (v < 1 || v > 1000) {
      throw new IllegalArgumentException("checkpoint interval must be in [1, 1000]");
    }
    checkpointIntervalBatches.set(v);
  }
}
