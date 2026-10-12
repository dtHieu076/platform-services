package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.dto.request.CompleteSsoCallbackRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoCallbackResponse;

public interface SsoFlowService {

  SsoAuthorizeRedirectResponse startAuthorize(String redirectUri);

  SsoCallbackResponse completeCallback(CompleteSsoCallbackRequest request);
}
