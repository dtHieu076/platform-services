package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.service.TeamLookupService;
import com.workflowplatform.core.identityaccess.user.integration.TeamCatalogPort;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeamCatalogAdapter implements TeamCatalogPort {

  private final TeamLookupService teamLookup;

  @Override
  public boolean allTeamsExist(Set<UUID> teamIds) {
    if (teamIds == null || teamIds.isEmpty()) {
      return true;
    }
    return teamIds.stream().allMatch(id -> teamLookup.findById(id).isPresent());
  }
}
