package com.workflowplatform.core.identityaccess.team.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class TeamCreationPolicy {

  public void validateUniqueSlug(boolean slugAlreadyExists) {
    if (slugAlreadyExists) {
      throw BusinessException.of(
          ErrorCode.TEAM_SLUG_ALREADY_EXISTS,
          "Mã slug định danh Team đã tồn tại trên hệ thống. " + "Vui lòng chọn slug khác.");
    }
  }
}
