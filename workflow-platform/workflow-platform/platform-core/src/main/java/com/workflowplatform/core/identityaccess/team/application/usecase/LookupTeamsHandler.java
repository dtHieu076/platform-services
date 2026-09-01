package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.port.in.LookupTeamsUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.query.LookupTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamLookupView;
import java.util.List;
import java.util.Objects;

public final class LookupTeamsHandler implements LookupTeamsUseCase {

    private final TeamQueryRepositoryPort queries;

    public LookupTeamsHandler(TeamQueryRepositoryPort queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    @Override
    public List<TeamLookupView> execute(LookupTeamsQuery input) {
        Objects.requireNonNull(input, "input");
        return queries.lookup(input);
    }
}
