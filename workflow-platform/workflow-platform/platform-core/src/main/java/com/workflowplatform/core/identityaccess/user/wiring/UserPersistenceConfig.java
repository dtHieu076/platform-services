package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHistoryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordResetTokenPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.RoleCatalogPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.TeamCatalogPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaPasswordHistoryRepositoryAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaPasswordResetTokenAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaUserAccountRepositoryAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaUserOwnershipGuardAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaUserQueryRepositoryAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaUserRoleRepositoryAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter.JpaUserTeamScopeRepositoryAdapter;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.PasswordHistoryJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserRoleJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.UserTeamScopeJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.PasswordHistorySpringDataRepository;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.PasswordResetTokenSpringDataRepository;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserRoleSpringDataRepository;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserSpringDataRepository;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserTeamScopeSpringDataRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserPersistenceConfig {

    @Bean
    public UserJpaMapper userJpaMapper() {
        return new UserJpaMapper();
    }

    @Bean
    public UserRoleJpaMapper userRoleJpaMapper() {
        return new UserRoleJpaMapper();
    }

    @Bean
    public UserTeamScopeJpaMapper userTeamScopeJpaMapper() {
        return new UserTeamScopeJpaMapper();
    }

    @Bean
    public PasswordHistoryJpaMapper passwordHistoryJpaMapper() {
        return new PasswordHistoryJpaMapper();
    }

    @Bean
    public UserAccountRepositoryPort userAccountRepositoryPort(
            UserSpringDataRepository repository,
            UserJpaMapper mapper) {
        return new JpaUserAccountRepositoryAdapter(repository, mapper);
    }

    @Bean
    public UserRoleRepositoryPort userRoleRepositoryPort(
            UserRoleSpringDataRepository repository,
            UserRoleJpaMapper mapper) {
        return new JpaUserRoleRepositoryAdapter(repository, mapper);
    }

    @Bean
    public UserTeamScopeRepositoryPort userTeamScopeRepositoryPort(
            UserTeamScopeSpringDataRepository repository,
            UserTeamScopeJpaMapper mapper) {
        return new JpaUserTeamScopeRepositoryAdapter(repository, mapper);
    }

    @Bean
    public UserQueryRepositoryPort userQueryRepositoryPort(
            UserSpringDataRepository users,
            UserRoleSpringDataRepository roles,
            UserTeamScopeSpringDataRepository scopes) {
        return new JpaUserQueryRepositoryAdapter(users, roles, scopes);
    }

    @Bean
    public PasswordHistoryRepositoryPort passwordHistoryRepositoryPort(
            PasswordHistorySpringDataRepository repository,
            PasswordHistoryJpaMapper mapper) {
        return new JpaPasswordHistoryRepositoryAdapter(repository, mapper);
    }

    @Bean
    public PasswordResetTokenPort passwordResetTokenPort(PasswordResetTokenSpringDataRepository repository) {
        return new JpaPasswordResetTokenAdapter(repository);
    }

    @Bean
    public UserOwnershipGuardPort userOwnershipGuardPort() {
        return new JpaUserOwnershipGuardAdapter();
    }

    @Bean
    public RoleCatalogPort roleCatalogPort() {
        return roleNames -> true;
    }

    @Bean
    public TeamCatalogPort teamCatalogPort() {
        return teamIds -> true;
    }
}
