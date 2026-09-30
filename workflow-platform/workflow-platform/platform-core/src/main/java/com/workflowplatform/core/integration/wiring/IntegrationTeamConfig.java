package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.identityaccess.lookup.application.port.in.TeamLookupUseCase;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.infrastructure.team.TeamLookupAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationTeamConfig {

    @Bean
    TeamLookupPort integrationTeamLookupPort(TeamLookupUseCase lookup) {
        return new TeamLookupAdapter(lookup);
    }
}
