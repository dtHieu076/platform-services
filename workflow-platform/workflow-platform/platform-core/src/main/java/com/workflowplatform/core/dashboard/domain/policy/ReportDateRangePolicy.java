package com.workflowplatform.core.dashboard.domain.policy;

import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public final class ReportDateRangePolicy {

  private static final Duration MAX_RANGE = Duration.ofDays(366);

  public void validate(ReportDateRange range) {
    if (range == null || range.from() == null || range.to() == null) {
      return;
    }
    if (Duration.between(range.from(), range.to()).compareTo(MAX_RANGE) > 0) {
      throw new IllegalArgumentException("REPORT_DATE_RANGE_TOO_LARGE");
    }
    if (range.to().isAfter(Instant.now().plus(Duration.ofMinutes(5)))) {
      throw new IllegalArgumentException("REPORT_DATE_RANGE_FUTURE_TO_INVALID");
    }
  }
}
