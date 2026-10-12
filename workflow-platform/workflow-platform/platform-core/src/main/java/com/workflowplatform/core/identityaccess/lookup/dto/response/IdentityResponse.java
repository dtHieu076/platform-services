package com.workflowplatform.core.identityaccess.lookup.dto.response;

import java.util.Set;
import java.util.UUID;

/**
 * Cross-module read projection cho tài khoản người dùng.
 *
 * <p>Đây là public contract — các module khác (incident, processdefinition,
 * integration, ...) dùng để hiển thị tên và kiểm tra trạng thái. Không
 * expose entity ra ngoài module để giữ ranh giới module.
 */
public record IdentityResponse(
    UUID id,
    String email,
    String displayName,
    boolean disabled,
    Set<String> roles,
    Set<UUID> teamScopeIds) {

  public IdentityResponse {
    roles = roles == null ? Set.of() : Set.copyOf(roles);
    teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);
  }

  /** Trạng thái suy diễn từ cờ disabled — dùng cho display. */
  public String status() {
    return disabled ? "disabled" : "active";
  }
}
