package com.workflowplatform.core.usertask.infrastructure.security;

import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.domain.policy.UserTaskReadScopePolicy;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class UserTaskScopeAuthorizationAdapter implements UserTaskScopeAuthorizationPort {

  private final UserTaskReadScopePolicy policy;

  @Override
  public void requireReadableUserTaskScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    policy.validateReadable(platformAdmin, scopedTeamIds);
  }

  @Override
  public void requireWritableUserTaskScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    policy.validateWritable(platformAdmin, scopedTeamIds);
  }
}
