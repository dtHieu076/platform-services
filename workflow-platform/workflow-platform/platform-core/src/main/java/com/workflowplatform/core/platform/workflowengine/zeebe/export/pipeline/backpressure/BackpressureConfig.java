package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.backpressure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình backpressure.
 *
 * <p><b>Chiến lược:</b>
 *
 * <ul>
 *   <li>{@code maxInflightRecords} — số record tối đa đang trong pipeline (đã append WAL nhưng chưa
 *       checkpoint). Vượt ngưỡng → 503.
 *   <li>{@code rejectPolicy} — REJECT (fail fast) hoặc BLOCK (chờ).
 *   <li>{@code blockTimeoutMs} — nếu BLOCK, thời gian chờ tối đa.
 * </ul>
 *
 * <p>Giá trị mặc định: 50,000 records — đủ cho ~50 giây ở tốc độ 1000 rec/s.
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.backpressure")
public record BackpressureConfig(
    long maxInflightRecords, String rejectPolicy, long blockTimeoutMs) {

  public BackpressureConfig {
    if (maxInflightRecords <= 0) {
      maxInflightRecords = 50_000L;
    }
    if (rejectPolicy == null || rejectPolicy.isBlank()) {
      rejectPolicy = "reject";
    }
    if (blockTimeoutMs <= 0) {
      blockTimeoutMs = 1_000L;
    }
  }

  public Policy resolvePolicy() {
    return "block".equalsIgnoreCase(rejectPolicy.trim()) ? Policy.BLOCK : Policy.REJECT;
  }

  public enum Policy {
    REJECT,
    BLOCK
  }
}
