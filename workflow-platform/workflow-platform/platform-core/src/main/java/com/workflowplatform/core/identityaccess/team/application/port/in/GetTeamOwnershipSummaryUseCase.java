package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.query.GetTeamOwnershipSummaryQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;

public interface GetTeamOwnershipSummaryUseCase {
    TeamOwnershipSummaryView execute(GetTeamOwnershipSummaryQuery input);
}
