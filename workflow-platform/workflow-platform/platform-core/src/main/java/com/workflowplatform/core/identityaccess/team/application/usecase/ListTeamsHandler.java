package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.port.in.ListTeamsUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.query.ListTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListView;

import java.util.Objects;

public final class ListTeamsHandler implements ListTeamsUseCase {

    private final TeamQueryRepositoryPort queries;

    public ListTeamsHandler(TeamQueryRepositoryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public TeamListView execute(ListTeamsQuery input) {
        Objects.requireNonNull(input, "input");

        return queries.list(input);
    }
}