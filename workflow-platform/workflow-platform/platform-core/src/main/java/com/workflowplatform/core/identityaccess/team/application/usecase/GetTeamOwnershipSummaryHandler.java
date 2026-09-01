package com.workflowplatform.core.identityaccess.team.application.usecase;

import com.workflowplatform.core.identityaccess.team.application.port.in.GetTeamOwnershipSummaryUseCase;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.application.query.GetTeamOwnershipSummaryQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import java.util.Objects;

public final class GetTeamOwnershipSummaryHandler implements GetTeamOwnershipSummaryUseCase {

    private final TeamOwnershipGuardPort ownership;

    public GetTeamOwnershipSummaryHandler(TeamOwnershipGuardPort ownership) {
        this.ownership = Objects.requireNonNull(ownership, "ownership");
    }

    @Override
    public TeamOwnershipSummaryView execute(GetTeamOwnershipSummaryQuery input) {
        Objects.requireNonNull(input, "input");
        return ownership.summarize(input.teamId());
    }
}
