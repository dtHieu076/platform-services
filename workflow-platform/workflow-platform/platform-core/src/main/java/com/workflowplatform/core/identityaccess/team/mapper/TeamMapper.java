package com.workflowplatform.core.identityaccess.team.mapper;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;

public final class TeamMapper {

    private TeamMapper() {
    }

    public static TeamDetailResponse toDetail(
            TeamEntity entity, TeamOwnershipSummaryResponse ownership) {
        if (entity == null) {
            return null;
        }
        return new TeamDetailResponse(
                entity.getId(),
                entity.getName(),
                entity.getDisplayName(),
                entity.getDescription(),
                ownership,
                entity.isDeleted(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static TeamListItemResponse toListItem(TeamEntity entity) {
        if (entity == null) {
            return null;
        }
        String status = entity.isDeleted() ? "deleted" : "active";
        return new TeamListItemResponse(
                entity.getId(),
                entity.getName(),
                entity.getDisplayName(),
                entity.getDescription(),
                status,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt());
    }

    public static TeamLookupResponse toLookup(TeamEntity entity) {
        if (entity == null) {
            return null;
        }
        return new TeamLookupResponse(entity.getId(), entity.getName(), entity.getDisplayName());
    }
}