package com.workflowplatform.core.identityaccess.lookup.application.usecase;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.TeamLookupUseCase;
import com.workflowplatform.core.identityaccess.lookup.application.view.TeamLookupView;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public final class TeamLookupUseCaseImpl implements TeamLookupUseCase {

  private final TeamRepositoryPort teams;

  @Override
  public Optional<TeamLookupView> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }

    return teams
        .findById(id)
        .map(
            team ->
                new TeamLookupView(
                    team.id().value(), team.name().value(), team.displayName().value()));
  }
}
