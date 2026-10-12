package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.service.TeamLookupService;
import com.workflowplatform.core.integration.integration.TeamLookupPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeamLookupAdapter implements TeamLookupPort {

  private final TeamLookupService lookup;

  @Override
  public boolean exists(UUID teamId) {
    return findSummary(teamId).isPresent();
  }

  @Override
  public Optional<TeamSummary> findSummary(UUID teamId) {
    if (teamId == null) {
      return Optional.empty();
    }
    return lookup.findById(teamId).map(team -> new TeamSummary(team.id(), team.displayName()));
  }
}
