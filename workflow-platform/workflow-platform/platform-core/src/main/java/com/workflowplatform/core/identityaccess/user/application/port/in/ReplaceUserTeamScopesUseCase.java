package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.UserDetailView;
import com.workflowplatform.core.identityaccess.user.application.command.ReplaceUserTeamScopesCommand;

public interface ReplaceUserTeamScopesUseCase {
    UserDetailView execute(ReplaceUserTeamScopesCommand command);
}
