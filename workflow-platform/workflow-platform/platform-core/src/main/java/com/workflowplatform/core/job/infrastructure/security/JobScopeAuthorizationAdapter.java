package com.workflowplatform.core.job.infrastructure.security;

import com.workflowplatform.core.job.application.port.out.JobScopeAuthorizationPort;
import com.workflowplatform.core.job.domain.policy.JobReadScopePolicy;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class JobScopeAuthorizationAdapter implements JobScopeAuthorizationPort {
  private final JobReadScopePolicy policy;

  @Override
  public void requireReadableJobScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    policy.validateReadableScope(platformAdmin, scopedTeamIds);
  }
}
