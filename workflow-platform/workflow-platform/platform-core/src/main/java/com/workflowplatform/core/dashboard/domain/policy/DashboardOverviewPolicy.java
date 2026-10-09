package com.workflowplatform.core.dashboard.domain.policy;

import com.workflowplatform.core.dashboard.domain.model.DashboardOverview;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class DashboardOverviewPolicy {
  public void validate(DashboardOverview overview) {
    Objects.requireNonNull(overview, "overview");
  }
}
