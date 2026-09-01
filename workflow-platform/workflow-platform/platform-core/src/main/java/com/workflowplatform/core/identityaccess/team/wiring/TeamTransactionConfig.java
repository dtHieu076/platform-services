package com.workflowplatform.core.identityaccess.team.wiring;

import com.workflowplatform.core.identityaccess.team.application.mapper.TeamViewMapper;
import com.workflowplatform.core.identityaccess.team.application.port.in.*;
import com.workflowplatform.core.identityaccess.team.application.port.out.*;
import com.workflowplatform.core.identityaccess.team.application.usecase.*;
import com.workflowplatform.core.identityaccess.team.domain.policy.*;
import com.workflowplatform.core.identityaccess.team.infrastructure.transaction.*;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.mapper.TeamRestMapper;
import com.workflowplatform.core.shared.application.port.out.CachePort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TeamTransactionConfig {

    @Bean
    public CreateTeamUseCase createTeamUseCase(
            TeamRepositoryPort teams,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamSlugPolicy slugPolicy,
            TeamCreationPolicy creationPolicy,
            TeamViewMapper mapper,
            Clock clock) {
        return new TransactionalCreateTeamUseCase(
                new CreateTeamHandler(teams, audit, actor, slugPolicy, creationPolicy, mapper, clock));
    }

    @Bean
    public GetTeamByIdUseCase getTeamByIdUseCase(TeamQueryRepositoryPort queries) {
        return new GetTeamByIdHandler(queries);
    }

    @Bean
    public ListTeamsUseCase listTeamsUseCase(TeamQueryRepositoryPort queries) {
        return new ListTeamsHandler(queries);
    }

    @Bean
    public UpdateTeamUseCase updateTeamUseCase(
            TeamRepositoryPort teams,
            TeamOwnershipGuardPort ownership,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamUpdatePolicy policy,
            TeamViewMapper mapper,
            Clock clock) {
        return new TransactionalUpdateTeamUseCase(
                new UpdateTeamHandler(teams, ownership, audit, actor, policy, mapper, clock));
    }

    @Bean
    public DeleteTeamUseCase deleteTeamUseCase(
            TeamRepositoryPort teams,
            TeamOwnershipGuardPort ownership,
            TeamAuditPort audit,
            CurrentActorPort actor,
            TeamDeletePolicy policy,
            CachePort cachePort,
            Clock clock) {
        return new TransactionalDeleteTeamUseCase(
                new DeleteTeamHandler(teams, ownership, audit, actor, policy, cachePort, clock));
    }

    @Bean
    public LookupTeamsUseCase lookupTeamsUseCase(TeamQueryRepositoryPort queries) {
        return new LookupTeamsHandler(queries);
    }

    @Bean
    public GetTeamOwnershipSummaryUseCase getTeamOwnershipSummaryUseCase(TeamOwnershipGuardPort ownership) {
        return new GetTeamOwnershipSummaryHandler(ownership);
    }

    @Bean
    public TeamRestMapper teamRestMapper() {
        return new TeamRestMapper();
    }
}
