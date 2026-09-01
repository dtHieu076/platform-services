package com.workflowplatform.core.identityaccess.team.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.team.application.command.*;
import com.workflowplatform.core.identityaccess.team.application.view.*;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.*;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.*;
import java.util.UUID;

public final class TeamRestMapper {

    public CreateTeamCommand toCommand(CreateTeamRequest r) {
        return new CreateTeamCommand(r.name(), r.displayName(), r.description());
    }

    public UpdateTeamCommand toCommand(UUID id, UpdateTeamRequest r) {
        return new UpdateTeamCommand(id, r.displayName(), r.description());
    }

    public DeleteTeamCommand toCommand(UUID id, DeleteTeamRequest r) {
        return new DeleteTeamCommand(
                id,
                r == null ? null : r.reason(),
                r != null && Boolean.TRUE.equals(r.confirmRisk()),
                r == null ? null : r.slugConfirmation()
        );
    }

    public TeamResponse toResponse(TeamView v) {
        return new TeamResponse(v.id(), v.name(), v.displayName(), v.description(), v.deleted(), v.createdAt(), v.updatedAt());
    }

    public TeamDetailResponse toResponse(TeamDetailView v) {
        return new TeamDetailResponse(v.id(), v.name(), v.displayName(), v.description(), v.ownership(), v.deleted(), v.createdAt(), v.updatedAt());
    }

    public TeamPageResponse toResponse(TeamPageView v) {
        return new TeamPageResponse(v.items().stream().map(this::toResponse).toList(), v.totalItems(), v.page(), v.pageSize());
    }

    public TeamLookupResponse toResponse(TeamLookupView v) {
        return new TeamLookupResponse(v.id(), v.name(), v.displayName());
    }

    public TeamOwnershipSummaryResponse toResponse(TeamOwnershipSummaryView v) {
        return new TeamOwnershipSummaryResponse(v.teamId(), v.processCount(), v.serviceCount(), v.topicCount(), v.deletionBlocked());
    }
}
