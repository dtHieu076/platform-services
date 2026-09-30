package com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.mapper.TeamJpaMapper;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository.TeamSpringDataRepository;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;

public final class JpaTeamRepositoryAdapter implements TeamRepositoryPort {

    private static final String TEAM_NAME_UNIQUE_CONSTRAINT = "uq_teams_name";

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

        return repo.existsByName(normalizeName(name));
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

        return repo.findByName(normalizeName(name)).map(mapper::toDomain);
    }

    @Override
    public Team save(Team team) {
        Objects.requireNonNull(team, "team");

        try {
            var entity = mapper.toEntity(team);

            var savedEntity = repo.saveAndFlush(entity);

            return mapper.toDomain(savedEntity);
        } catch (DataIntegrityViolationException exception) {
            if (isTeamNameUniqueViolation(exception)) {
                throw BusinessException.of(ErrorCode.TEAM_SLUG_ALREADY_EXISTS,
                        "Mã slug định danh Team đã tồn tại trên hệ thống. " + "Vui lòng chọn slug khác.");
            }

            throw exception;
        }
    }

    private String normalizeName(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isTeamNameUniqueViolation(Throwable throwable) {
        Throwable current = throwable;

        while (current != null) {
            String message = current.getMessage();

            if (message != null && message.toLowerCase(Locale.ROOT).contains(TEAM_NAME_UNIQUE_CONSTRAINT)) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}