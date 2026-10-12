package com.workflowplatform.core.identityaccess.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserProfileRequest(@NotBlank @Size(min = 2, max = 120) String displayName) {}
