package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.command.DeleteTeamCommand;

public interface DeleteTeamUseCase {
    Void execute(DeleteTeamCommand input);
}
