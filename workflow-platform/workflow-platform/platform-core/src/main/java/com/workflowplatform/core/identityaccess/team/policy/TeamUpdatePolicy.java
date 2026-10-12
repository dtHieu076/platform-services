package com.workflowplatform.core.identityaccess.team.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class TeamUpdatePolicy {

  public void validateNotDeleted(boolean deleted) {
    if (deleted) {
      throw BusinessException.of(
          ErrorCode.TEAM_ALREADY_DELETED, "Không thể cập nhật thông tin Team đã bị xóa mềm.");
    }
  }

  public void validateSlugImmutable(String existingSlug, String incomingSlug) {
    if (incomingSlug != null
        && !incomingSlug.isBlank()
        && !existingSlug.equalsIgnoreCase(incomingSlug.trim())) {
      throw BusinessException.of(
          ErrorCode.TEAM_SLUG_IMMUTABLE,
          "Mã định danh slug của Team là thuộc tính bất biến và không được phép chỉnh sửa.");
    }
  }
}
