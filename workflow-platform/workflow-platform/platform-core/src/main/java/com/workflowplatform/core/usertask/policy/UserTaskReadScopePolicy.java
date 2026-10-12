package com.workflowplatform.core.usertask.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserTaskReadScopePolicy {

  public void validateReadable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    if (platformAdmin) {
      return;
    }
    if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "USER_TASK_READ_SCOPE_REQUIRED");
    }
  }

  public void validateWritable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
    if (platformAdmin) {
      return;
    }
    if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "USER_TASK_WRITE_SCOPE_REQUIRED");
    }
  }
}
