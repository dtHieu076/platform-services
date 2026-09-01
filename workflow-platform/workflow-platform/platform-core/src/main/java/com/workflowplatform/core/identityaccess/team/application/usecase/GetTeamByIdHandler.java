package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.port.in.GetTeamByIdUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.query.GetTeamByIdQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import java.util.Objects;

public final class GetTeamByIdHandler implements GetTeamByIdUseCase {

    private final TeamQueryRepositoryPort queries;

    public GetTeamByIdHandler(TeamQueryRepositoryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public TeamDetailView execute(GetTeamByIdQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.getDetail(input);
    }
}
