package com.workflowplatform.core.identityaccess.team.application.view;

import java.util.List;

public record TeamListView(List<TeamListItemView> items, TeamPaginationView pagination, TeamSortView sort, TeamFilterView filter) {
    public TeamListView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}