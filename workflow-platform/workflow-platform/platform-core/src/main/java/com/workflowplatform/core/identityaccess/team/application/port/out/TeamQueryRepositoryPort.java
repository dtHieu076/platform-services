package com.workflowplatform.core.identityaccess.team.application.port.out;

import com.workflowplatform.core.identityaccess.team.application.query.*;
import com.workflowplatform.core.identityaccess.team.application.view.*;
import java.util.List;

public interface TeamQueryRepositoryPort {
    TeamDetailView getDetail(GetTeamByIdQuery query);

    TeamListView list(ListTeamsQuery query);

    List<TeamLookupView> lookup(LookupTeamsQuery query);
}
