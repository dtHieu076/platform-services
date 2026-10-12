package com.workflowplatform.core.dashboard.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class ReportDateRangePolicy {

  private static final Duration MAX_RANGE = Duration.ofDays(366);
  private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);

  public void validate(Instant from, Instant to) {
    if (from == null || to == null) {
      return;
    }
    if (from.isAfter(to)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "REPORT_DATE_RANGE_INVALID");
    }
    if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "REPORT_DATE_RANGE_TOO_LARGE");
    }
    if (to.isAfter(Instant.now().plus(FUTURE_TOLERANCE))) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "REPORT_DATE_RANGE_FUTURE_TO_INVALID");
    }
  }
}
