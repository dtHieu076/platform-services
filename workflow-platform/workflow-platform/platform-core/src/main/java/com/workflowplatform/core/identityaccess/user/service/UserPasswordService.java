package com.workflowplatform.core.identityaccess.user.service;

import com.workflowplatform.core.identityaccess.user.dto.request.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordResetResponse;
import java.util.UUID;

public interface UserPasswordService {

  PasswordChangeResponse changeMyPassword(
      UUID userId, ChangeMyPasswordRequest request, String ip, String userAgent);

  PasswordResetResponse adminReset(
      UUID adminId,
      UUID targetUserId,
      AdminResetUserPasswordRequest request,
      String ip,
      String userAgent);
}
