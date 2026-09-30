package com.workflowplatform.core.identityaccess.team.application.mapper;

import com.workflowplatform.core.identityaccess.team.application.view.*;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;

public final class TeamViewMapper {

    public TeamDetailView toDetail(Team t, TeamOwnershipSummaryView ownership) {
        return new TeamDetailView(
                t.id().value(),
                t.name().value(),
                t.displayName().value(),
                t.description() == null ? null : t.description().value(),
                ownership,
                t.deleted(),
                t.createdAt(),
                t.updatedAt()
        );
    }
}
