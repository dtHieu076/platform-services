package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình cache state cho reducers.
 *
 * @param maxSizeEntries số entry tối đa — mỗi entry ~200 byte trên heap
 * @param maxWeightBytes tổng byte tối đa — bảo vệ heap khi state lớn
 * @param ttlSeconds TTL — entry tự hết hạn nếu không được touch
 * @param recordStats bật thống kê hit/miss (tắt ở production để tiết kiệm CPU)
 */
@ConfigurationProperties(prefix = "platform.zeebe-export.pipeline.state-cache")
public record StateCacheConfig(
    Long maxSizeEntries, Long maxWeightBytes, Long ttlSeconds, Boolean recordStats) {

  public StateCacheConfig {
    if (maxSizeEntries == null || maxSizeEntries <= 0) maxSizeEntries = 200_000L;
    if (maxWeightBytes == null || maxWeightBytes <= 0) maxWeightBytes = 256L * 1024 * 1024;
    if (ttlSeconds == null || ttlSeconds <= 0) ttlSeconds = 600L; // 10 phút
    if (recordStats == null) recordStats = Boolean.FALSE;
  }
}
