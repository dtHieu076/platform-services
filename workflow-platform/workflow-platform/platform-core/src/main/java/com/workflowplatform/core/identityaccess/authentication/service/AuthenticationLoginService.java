package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.dto.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;

public interface AuthenticationLoginService {

    AuthenticationSessionResponse login(LocalLoginRequest request, String ipAddress, String userAgent);

    AuthenticationSessionResponse loginWithGoogle(String idToken, String ipAddress, String userAgent);
}
