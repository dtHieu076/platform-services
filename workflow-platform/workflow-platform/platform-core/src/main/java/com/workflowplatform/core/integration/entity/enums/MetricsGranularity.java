package com.workflowplatform.core.integration.entity.enums;

import java.util.Locale;

/**
 * Độ chi tiết của metrics khi truy vấn theo range.
 *
 * <ul>
 *   <li>HOUR — range ≤ 48h, đọc từ service_metrics_hourly
 *   <li>DAY — range ≤ 90 ngày, đọc từ service_metrics_daily
 *   <li>WEEK — range ≤ 365 ngày, rollup từ daily
 *   <li>MONTH — range > 365 ngày, rollup từ daily
 * </ul>
 */
public enum MetricsGranularity {
  HOUR,
  DAY,
  WEEK,
  MONTH;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static MetricsGranularity from(String value) {
    if (value == null || value.isBlank()) {
      return DAY;
    }
    return valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}
