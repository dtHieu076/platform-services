package com.workflowplatform.core.dashboard.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ReportExportPolicy {

  private static final Set<String> ALLOWED_SCOPES = Set.of("instances", "incidents", "jobs");
  private static final Set<String> ALLOWED_FORMATS = Set.of("csv", "excel");

  /** Validate + normalize scope. Trả về lowercase. */
  public String normalizeScope(String scope) {
    if (scope == null || scope.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EXPORT_SCOPE_REQUIRED");
    }
    String normalized = scope.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED_SCOPES.contains(normalized)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EXPORT_SCOPE_UNSUPPORTED");
    }
    return normalized;
  }

  /** Validate + normalize format. Null/blank → "csv" (default). */
  public String normalizeFormat(String format) {
    if (format == null || format.isBlank()) {
      return "csv";
    }
    String normalized = format.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED_FORMATS.contains(normalized)) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EXPORT_FORMAT_UNSUPPORTED");
    }
    return normalized;
  }
}
