package com.workflowplatform.core.dashboard.domain.policy;

import com.workflowplatform.core.dashboard.domain.model.ReportExportRequest;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class ReportExportPolicy {
  public void validate(ReportExportRequest request) {
    Objects.requireNonNull(request, "reportExportRequest");
    Objects.requireNonNull(request.scope(), "exportScope");
    Objects.requireNonNull(request.format(), "exportFormat");
  }
}
