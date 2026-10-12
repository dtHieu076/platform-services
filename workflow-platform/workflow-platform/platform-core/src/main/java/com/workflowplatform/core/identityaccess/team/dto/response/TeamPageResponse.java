package com.workflowplatform.core.identityaccess.team.dto.response;

import java.util.List;

public record TeamPageResponse(
    List<TeamListItemResponse> items,
    TeamPaginationResponse pagination,
    TeamSortResponse sort,
    TeamFilterResponse filter) {

  public TeamPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}
