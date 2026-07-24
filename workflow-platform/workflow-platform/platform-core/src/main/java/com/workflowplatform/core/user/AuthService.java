package com.workflowplatform.core.user;

import com.workflowplatform.core.user.dto.LoginRequest;
import com.workflowplatform.core.user.dto.LoginResponse;
import com.workflowplatform.core.user.dto.SsoConfigRequest;
import com.workflowplatform.core.user.dto.SsoTestConnectionResponse;

import java.util.Map;

/**
 * Service contract for SSO configuration use cases (UC-52).
 * A local-account fallback must always remain available for Platform Admin
 * in case SSO configuration is incorrect, per the use case exception flow.
 */
public interface AuthService {

    // UC-52: save SSO provider configuration
    Map<String, Object> configureSso(SsoConfigRequest request);

    // UC-52: test connectivity to the SSO provider without activating it
    SsoTestConnectionResponse testSsoConnection(SsoConfigRequest request);

    LoginResponse login(LoginRequest request);
}
