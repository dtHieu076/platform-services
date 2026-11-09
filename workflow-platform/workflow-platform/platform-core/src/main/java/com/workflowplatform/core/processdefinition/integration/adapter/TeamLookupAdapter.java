package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.processdefinition.integration.TeamLookupPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeamLookupAdapter implements TeamLookupPort {

    private final LookupService lookup;

    @Override
    public boolean exists(UUID teamId) {
        return teamId != null && lookup.findTeamById(teamId).isPresent();
    }

    @Override
    public String displayName(UUID teamId) {
        if (teamId == null) {
            return null;
        }
        return lookup.findTeamById(teamId).map(team -> team.displayName()).orElse(null);
    }
}