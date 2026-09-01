package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.infrastructure.team.TeamLookupAdapter;
import org.springframework.context.annotation.*;

@Configuration
public class IntegrationTeamConfig {
    @Bean TeamLookupPort integrationTeamLookupPort(){return new TeamLookupAdapter();}
}
