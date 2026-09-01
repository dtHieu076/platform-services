package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.command.UpdateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;

public interface UpdateTeamUseCase {
    TeamDetailView execute(UpdateTeamCommand input);
}
