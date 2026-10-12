package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.LogoutResponse;

public interface AuthenticationSessionService {

  AuthenticationSessionResponse refresh(
      String rawRefreshToken, String ipAddress, String userAgent);

  LogoutResponse logout(String rawRefreshToken, String accessToken);
}
