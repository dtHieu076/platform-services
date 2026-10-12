package com.workflowplatform.core.notification.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class NotificationScopePolicy {

  public void requireEnvironment(UUID environmentId) {
    if (environmentId == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "environmentId is required");
    }
  }

  public void requireTeamScope(
      UUID ownerTeamId, boolean platformAdmin, java.util.Set<UUID> scopedTeamIds) {
    if (platformAdmin) {
      return;
    }
    if (ownerTeamId == null || scopedTeamIds == null || !scopedTeamIds.contains(ownerTeamId)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied to team scope");
    }
  }
}
