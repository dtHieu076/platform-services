package com.workflowplatform.core.identityaccess.team.application.port.in;

import com.workflowplatform.core.identityaccess.team.application.query.LookupTeamsQuery;
import com.workflowplatform.core.identityaccess.team.application.view.TeamLookupView;
import java.util.List;

public interface LookupTeamsUseCase {
    List<TeamLookupView> execute(LookupTeamsQuery input);
}
