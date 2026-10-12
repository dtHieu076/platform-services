package com.workflowplatform.core.identityaccess.authentication.dto.response;

import java.util.UUID;

public record SsoCallbackResponse(String token, String redirectUrl, UUID userId, String email) {}
