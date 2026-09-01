package com.workflowplatform.core.identityaccess.team.application.view;

import java.util.List;

public record TeamPageView(
        List<TeamView> items,
        long totalItems,
        int page,
        int pageSize
) {}
