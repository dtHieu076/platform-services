package com.workflowplatform.core.identityaccess.team.wiring;

import com.workflowplatform.core.identityaccess.team.application.port.out.TeamOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.team.application.port.out.TeamRepositoryPort;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter.JpaTeamOwnershipGuardAdapter;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter.JpaTeamQueryRepositoryAdapter;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.adapter.JpaTeamRepositoryAdapter;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.mapper.TeamJpaMapper;
import com.workflowplatform.core.identityaccess.team.infrastructure.persistence.repository.TeamSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class TeamPersistenceConfig {

    @Bean
    public TeamJpaMapper teamJpaMapper() {
        return new TeamJpaMapper();
    }

    @Bean
    public TeamOwnershipGuardPort teamOwnershipGuardPort(JdbcTemplate jdbcTemplate) {
        return new JpaTeamOwnershipGuardAdapter(jdbcTemplate);
    }

    @Bean
    public TeamRepositoryPort teamRepositoryPort(TeamSpringDataRepository repository, TeamJpaMapper mapper) {
        return new JpaTeamRepositoryAdapter(repository, mapper);
    }

    @Bean
    public TeamQueryRepositoryPort teamQueryRepositoryPort(TeamSpringDataRepository repository, TeamOwnershipGuardPort guard) {
        return new JpaTeamQueryRepositoryAdapter(repository, guard);
    }
}
