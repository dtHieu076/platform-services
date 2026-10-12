package com.workflowplatform.core.identityaccess.user.dto.response;

import java.util.UUID;

public record UserLookupResponse(UUID id, String email, String displayName) {}
