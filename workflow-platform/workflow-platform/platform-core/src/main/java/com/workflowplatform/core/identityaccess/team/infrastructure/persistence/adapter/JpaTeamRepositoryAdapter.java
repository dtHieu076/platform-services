package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.mapper.TeamJpaMapper;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository.TeamSpringDataRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JpaTeamRepositoryAdapter implements TeamRepositoryPort {

    private final TeamSpringDataRepository repo;
    private final TeamJpaMapper mapper;

    public JpaTeamRepositoryAdapter(TeamSpringDataRepository repo, TeamJpaMapper mapper) {
        this.repo = Objects.requireNonNull(repo, "repo");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public boolean existsByName(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        return repo.existsByName(name.trim().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public Optional<Team> findById(UUID teamId) {
        if (teamId == null) {
            return Optional.empty();
        }
        return repo.findById(teamId).map(mapper::toDomain);
    }

    @Override
    public Optional<Team> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return repo.findByName(name.trim().toLowerCase(java.util.Locale.ROOT)).map(mapper::toDomain);
    }

    @Override
    public Team save(Team team) {
        Objects.requireNonNull(team, "team");
        return mapper.toDomain(repo.save(mapper.toEntity(team)));
    }
}
