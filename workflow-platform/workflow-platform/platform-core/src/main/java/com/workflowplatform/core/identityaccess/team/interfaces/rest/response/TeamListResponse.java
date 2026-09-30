package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import com.workflowplatform.core.shared.interfaces.rest.response.ResponseMeta;

import java.util.List;

public record TeamListResponse(
        boolean success,
        List<TeamListItemResponse> data,
        TeamPaginationResponse pagination,
        TeamSortResponse sort,
        TeamFilterResponse filter,
        ResponseMeta meta
) {

    public TeamListResponse {
        data = data == null
                ? List.of()
                : List.copyOf(data);
    }
}