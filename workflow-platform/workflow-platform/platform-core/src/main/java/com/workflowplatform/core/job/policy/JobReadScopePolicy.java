package com.workflowplatform.core.job.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JobReadScopePolicy {

  public void validateReadableScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    if (platformAdmin) {
      return;
    }
    if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "JOB_READ_SCOPE_REQUIRED");
    }
  }
}
