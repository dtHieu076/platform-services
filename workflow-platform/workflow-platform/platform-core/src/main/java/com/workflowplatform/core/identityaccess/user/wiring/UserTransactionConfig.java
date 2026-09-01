package com.workflowplatform.core.identityaccess.user.wiring;

import com.workflowplatform.core.identityaccess.user.application.mapper.UserProfileViewMapper;
import com.workflowplatform.core.identityaccess.user.application.mapper.UserViewMapper;
import com.workflowplatform.core.identityaccess.user.application.port.in.AdminResetUserPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.ChangeMyPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.CreateUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.DisableUserUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.GetMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.GetUserActivityHistoryUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.GetUserByIdUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.ListUsersUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.LogoutUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.LookupUsersUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.RefreshUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserRolesUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.ReplaceUserTeamScopesUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.UpdateUserProfileUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.out.CurrentUserPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHistoryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.RoleCatalogPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.TeamCatalogPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAuditPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserInvitationPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserOwnershipGuardPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserQueryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserSessionPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserTeamScopeRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.usecase.AdminResetUserPasswordHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.ChangeMyPasswordHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.CreateUserHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.DisableUserHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.GetMyProfileHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.GetUserActivityHistoryHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.GetUserByIdHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.ListUsersHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.LogoutUserSessionHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.LookupUsersHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.RefreshUserSessionHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.ReplaceUserRolesHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.ReplaceUserTeamScopesHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.UpdateMyProfileHandler;
import com.workflowplatform.core.identityaccess.user.application.usecase.UpdateUserProfileHandler;
import com.workflowplatform.core.identityaccess.user.domain.policy.AdminPasswordResetPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserCreationPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserDisablePolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserPasswordPolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserRolePolicy;
import com.workflowplatform.core.identityaccess.user.domain.policy.UserTeamScopePolicy;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalAdminResetUserPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalChangeMyPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalCreateUserUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalDisableUserUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalLogoutUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalRefreshUserSessionUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalReplaceUserRolesUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalReplaceUserTeamScopesUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalUpdateMyProfileUseCase;
import com.workflowplatform.core.identityaccess.user.infrastructure.transaction.TransactionalUpdateUserProfileUseCase;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserPasswordRestMapper;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserProfileRestMapper;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserRestMapper;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserSessionRestMapper;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserTransactionConfig {

    @Bean
    public CreateUserUseCase createUserUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            RoleCatalogPort roleCatalog,
            TeamCatalogPort teamCatalog,
            PasswordHashPort passwordHash,
            CurrentUserPort currentUser,
            UserAuditPort audit,
            UserInvitationPort invitation,
            UserCreationPolicy policy,
            UserViewMapper mapper,
            Clock clock) {
        return new TransactionalCreateUserUseCase(
                new CreateUserHandler(
                        accounts,
                        roles,
                        scopes,
                        roleCatalog,
                        teamCatalog,
                        passwordHash,
                        currentUser,
                        audit,
                        invitation,
                        policy,
                        mapper,
                        clock));
    }

    @Bean
    public GetUserByIdUseCase getUserByIdUseCase(UserQueryRepositoryPort queryRepository) {
        return new GetUserByIdHandler(queryRepository);
    }

    @Bean
    public ListUsersUseCase listUsersUseCase(UserQueryRepositoryPort queryRepository) {
        return new ListUsersHandler(queryRepository);
    }

    @Bean
    public UpdateUserProfileUseCase updateUserProfileUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            CurrentUserPort currentUser,
            UserAuditPort audit,
            UserViewMapper mapper,
            Clock clock) {
        return new TransactionalUpdateUserProfileUseCase(
                new UpdateUserProfileHandler(
                        accounts,
                        roles,
                        scopes,
                        currentUser,
                        audit,
                        mapper,
                        clock));
    }

    @Bean
    public DisableUserUseCase disableUserUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserOwnershipGuardPort ownershipGuard,
            CurrentUserPort currentUser,
            UserAuditPort audit,
            UserDisablePolicy policy,
            Clock clock) {
        return new TransactionalDisableUserUseCase(
                new DisableUserHandler(
                        accounts,
                        roles,
                        ownershipGuard,
                        currentUser,
                        audit,
                        policy,
                        clock));
    }

    @Bean
    public ReplaceUserRolesUseCase replaceUserRolesUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            RoleCatalogPort roleCatalog,
            CurrentUserPort currentUser,
            UserAuditPort audit,
            UserRolePolicy policy,
            UserViewMapper mapper) {
        return new TransactionalReplaceUserRolesUseCase(
                new ReplaceUserRolesHandler(
                        accounts,
                        roles,
                        scopes,
                        roleCatalog,
                        currentUser,
                        audit,
                        policy,
                        mapper));
    }

    @Bean
    public ReplaceUserTeamScopesUseCase replaceUserTeamScopesUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            TeamCatalogPort teamCatalog,
            UserSessionPort sessions,
            CurrentUserPort currentUser,
            UserAuditPort audit,
            UserTeamScopePolicy policy,
            UserViewMapper mapper) {
        return new TransactionalReplaceUserTeamScopesUseCase(
                new ReplaceUserTeamScopesHandler(
                        accounts,
                        roles,
                        scopes,
                        teamCatalog,
                        sessions,
                        currentUser,
                        audit,
                        policy,
                        mapper));
    }

    @Bean
    public GetMyProfileUseCase getMyProfileUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            UserProfileViewMapper mapper) {
        return new GetMyProfileHandler(accounts, roles, scopes, mapper);
    }

    @Bean
    public UpdateMyProfileUseCase updateMyProfileUseCase(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            UserTeamScopeRepositoryPort scopes,
            UserAuditPort audit,
            UserProfileViewMapper mapper,
            Clock clock) {
        return new TransactionalUpdateMyProfileUseCase(
                new UpdateMyProfileHandler(accounts, roles, scopes, audit, mapper, clock));
    }

    @Bean
    public ChangeMyPasswordUseCase changeMyPasswordUseCase(
            UserAccountRepositoryPort accounts,
            PasswordHashPort passwordHash,
            PasswordHistoryRepositoryPort passwordHistory,
            UserSessionPort sessions,
            UserAuditPort audit,
            ClockPort clock,
            UserPasswordPolicy policy) {
        return new TransactionalChangeMyPasswordUseCase(
                new ChangeMyPasswordHandler(
                        accounts,
                        passwordHash,
                        passwordHistory,
                        sessions,
                        audit,
                        clock,
                        policy));
    }

    @Bean
    public AdminResetUserPasswordUseCase adminResetUserPasswordUseCase(
            UserAccountRepositoryPort accounts,
            PasswordHashPort passwordHash,
            PasswordHistoryRepositoryPort passwordHistory,
            CurrentUserPort currentUser,
            UserSessionPort sessions,
            UserAuditPort audit,
            ClockPort clock,
            AdminPasswordResetPolicy resetPolicy) {
        return new TransactionalAdminResetUserPasswordUseCase(
                new AdminResetUserPasswordHandler(
                        accounts,
                        passwordHash,
                        passwordHistory,
                        currentUser,
                        sessions,
                        audit,
                        clock,
                        resetPolicy));
    }

    @Bean
    public RefreshUserSessionUseCase refreshUserSessionUseCase(UserSessionPort sessions) {
        return new TransactionalRefreshUserSessionUseCase(
                new RefreshUserSessionHandler(sessions));
    }

    @Bean
    public LogoutUserSessionUseCase logoutUserSessionUseCase(UserSessionPort sessions) {
        return new TransactionalLogoutUserSessionUseCase(
                new LogoutUserSessionHandler(sessions));
    }

    @Bean
    public GetUserActivityHistoryUseCase getUserActivityHistoryUseCase(UserQueryRepositoryPort queryRepository) {
        return new GetUserActivityHistoryHandler(queryRepository);
    }

    @Bean
    public LookupUsersUseCase lookupUsersUseCase(UserQueryRepositoryPort queryRepository) {
        return new LookupUsersHandler(queryRepository);
    }

    @Bean
    public UserRestMapper userRestMapper() {
        return new UserRestMapper();
    }

    @Bean
    public UserProfileRestMapper userProfileRestMapper() {
        return new UserProfileRestMapper();
    }

    @Bean
    public UserPasswordRestMapper userPasswordRestMapper() {
        return new UserPasswordRestMapper();
    }

    @Bean
    public UserSessionRestMapper userSessionRestMapper() {
        return new UserSessionRestMapper();
    }
}
