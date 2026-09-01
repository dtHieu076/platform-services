package com.workflowplatform.core.identityaccess.team.application.port.out;

import com.workflowplatform.core.identityaccess.team.domain.model.Team;
import java.util.Optional;
import java.util.UUID;

public interface TeamRepositoryPort {
    boolean existsByName(String name);
    Optional<Team> findById(UUID teamId);
    Optional<Team> findByName(String name);
    Team save(Team team);
}
