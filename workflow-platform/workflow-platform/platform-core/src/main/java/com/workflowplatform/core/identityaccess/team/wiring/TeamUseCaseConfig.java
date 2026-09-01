package com.workflowplatform.core.identityaccess.team.wiring;

import com.workflowplatform.core.identityaccess.team.application.mapper.TeamViewMapper;
import com.workflowplatform.core.identityaccess.team.domain.policy.*;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TeamUseCaseConfig {

    @Bean
    public Clock teamClock() {
        return Clock.systemUTC();
    }

    @Bean
    public TeamViewMapper teamViewMapper() {
        return new TeamViewMapper();
    }

    @Bean
    public TeamSlugPolicy teamSlugPolicy() {
        return new TeamSlugPolicy();
    }

    @Bean
    public TeamCreationPolicy teamCreationPolicy() {
        return new TeamCreationPolicy();
    }

    @Bean
    public TeamUpdatePolicy teamUpdatePolicy() {
        return new TeamUpdatePolicy();
    }

    @Bean
    public TeamDeletePolicy teamDeletePolicy() {
        return new TeamDeletePolicy();
    }
}
