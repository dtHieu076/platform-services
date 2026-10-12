package com.workflowplatform.core.identityaccess.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

public record CreateUserRequest(
    @NotBlank(message = "Email không được để trống")
        @Email(message = "Email không đúng định dạng")
        @Size(max = 254)
        String email,
    @NotBlank(message = "Tên hiển thị không được để trống") @Size(min = 2, max = 120)
        String displayName,
    Set<String> roles,
    Set<UUID> teamScopeIds,
    boolean sendInvitation) {

  public CreateUserRequest {
    roles = roles == null ? Set.of() : Set.copyOf(roles);
    teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);
  }
}
