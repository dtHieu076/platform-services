package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.domain.model.ServicePrincipal;
import com.workflowplatform.core.jobgateway.integration.RateLimitPort;
import org.springframework.stereotype.Component;

@Component
public final class RateLimitAdapter implements RateLimitPort {
  @Override
  public void check(ServicePrincipal principal, String action) {
    // Adapter boundary. Wire to platform rate limit service in a later hardening pass if needed.
  }
}
