package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Business rules cho việc chọn granularity, validate range, và tính previous period.
 *
 * <p>Không truy cập DB — pure logic, dễ test.
 */
@Component
public class ServiceMetricsRangeResolver {

  private static final Duration MAX_RANGE = Duration.ofDays(366);
  private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);

  /** Range ≤ 48h → granularity HOUR. */
  private static final Duration HOURLY_THRESHOLD = Duration.ofHours(48);

  /** Range ≤ 90 ngày → granularity DAY. */
  private static final Duration DAILY_THRESHOLD = Duration.ofDays(90);

  /** Range ≤ 365 ngày → granularity WEEK. Còn lại là MONTH. */
  private static final Duration WEEKLY_THRESHOLD = Duration.ofDays(365);

  // ============================================================
  // VALIDATE
  // ============================================================

  public void validate(Instant from, Instant to) {
    if (from == null || to == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_REQUIRED");
    }
    if (from.isAfter(to)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_INVALID");
    }
    if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_TOO_LARGE");
    }
    if (to.isAfter(Instant.now().plus(FUTURE_TOLERANCE))) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "METRICS_RANGE_FUTURE_TO_INVALID");
    }
  }

  // ============================================================
  // GRANULARITY
  // ============================================================

  /**
   * Nếu client chỉ định granularity → tôn trọng (giả sử đã validate ở controller). Ngược lại chọn
   * theo độ dài range.
   */
  public MetricsGranularity resolveGranularity(
      Instant from, Instant to, MetricsGranularity requested) {

    if (requested != null) {
      return requested;
    }
    Duration range = Duration.between(from, to);
    if (range.compareTo(HOURLY_THRESHOLD) <= 0) {
      return MetricsGranularity.HOUR;
    }
    if (range.compareTo(DAILY_THRESHOLD) <= 0) {
      return MetricsGranularity.DAY;
    }
    if (range.compareTo(WEEKLY_THRESHOLD) <= 0) {
      return MetricsGranularity.WEEK;
    }
    return MetricsGranularity.MONTH;
  }

  // ============================================================
  // PREVIOUS PERIOD
  // ============================================================

  /** Kỳ liền trước có cùng độ dài, kết thúc ngay trước `from` hiện tại. */
  public PreviousPeriod previousPeriod(Instant from, Instant to) {
    Duration range = Duration.between(from, to);
    Instant prevTo = from;
    Instant prevFrom = from.minus(range);
    return new PreviousPeriod(prevFrom, prevTo);
  }

  public record PreviousPeriod(Instant from, Instant to) {}
}
