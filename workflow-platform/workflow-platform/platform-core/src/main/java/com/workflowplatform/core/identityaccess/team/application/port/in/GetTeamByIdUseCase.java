package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.query.GetTeamByIdQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;

public interface GetTeamByIdUseCase {
    TeamDetailView execute(GetTeamByIdQuery input);
}
