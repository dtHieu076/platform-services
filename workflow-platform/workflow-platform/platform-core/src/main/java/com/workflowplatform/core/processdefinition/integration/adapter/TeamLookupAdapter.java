package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.dto.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.lookup.service.TeamLookupService;
import com.workflowplatform.core.processdefinition.integration.TeamLookupPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeamLookupAdapter implements TeamLookupPort {

  private final TeamLookupService teamLookup;

  @Override
  public boolean exists(UUID teamId) {
    return teamId != null && teamLookup.findById(teamId).isPresent();
  }

  @Override
  public String displayName(UUID teamId) {
    if (teamId == null) {
      return null;
    }
    return teamLookup.findById(teamId).map(TeamLookupResponse::displayName).orElse(null);
  }
}
