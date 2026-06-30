package com.workflow_platform.core.user.dto;

import lombok.Value;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;

@Value
public class CreateUserRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email;
    @NotBlank(message = "Display name is required")
    String displayName;
    @NotBlank(message = "Auth type is required")
    String authType;
    String password;
    List<UUID> initialRoleIds;
    List<UUID> teamScopeIds;
}
