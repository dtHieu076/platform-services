package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.query.ListTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamListView;

public interface ListTeamsUseCase {

    TeamListView execute(ListTeamsQuery input);
}