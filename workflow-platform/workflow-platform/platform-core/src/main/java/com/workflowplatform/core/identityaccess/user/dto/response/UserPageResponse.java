package com.workflowplatform.core.identityaccess.user.dto.response;

import java.util.List;

public record UserPageResponse(List<UserResponse> items, long totalItems, int page, int pageSize) {
  public UserPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
