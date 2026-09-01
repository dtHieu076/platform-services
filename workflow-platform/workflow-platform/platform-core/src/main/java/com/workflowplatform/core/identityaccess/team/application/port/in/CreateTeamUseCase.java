package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.command.CreateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;

public interface CreateTeamUseCase {
    TeamDetailView execute(CreateTeamCommand input);
}
