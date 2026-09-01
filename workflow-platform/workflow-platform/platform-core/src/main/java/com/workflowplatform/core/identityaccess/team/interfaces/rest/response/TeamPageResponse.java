package com.workflowplatform.core.identityaccess.team.interfaces.rest.response;

import java.util.List;

public record TeamPageResponse(
        List<TeamResponse> items,
        long totalItems,
        int page,
        int pageSize
) {}
