package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.mapper;

import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.entity.TeamJpaEntity;

public final class TeamJpaMapper {

    public Team toDomain(TeamJpaEntity e) {
        if (e == null) {
            return null;
        }
        return Team.reconstitute(
                e.getId(),
                e.getName(),
                e.getDisplayName(),
                e.getDescription(),
                e.getDeletedAt(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public TeamJpaEntity toEntity(Team t) {
        if (t == null) {
            return null;
        }
        TeamJpaEntity e = new TeamJpaEntity();
        e.setId(t.id().value());
        e.setName(t.name().value());
        e.setDisplayName(t.displayName().value());
        e.setDescription(t.description() == null ? null : t.description().value());
        e.setDeletedAt(t.deletedAt());
        e.setCreatedAt(t.createdAt());
        e.setUpdatedAt(t.updatedAt());
        return e;
    }
}
