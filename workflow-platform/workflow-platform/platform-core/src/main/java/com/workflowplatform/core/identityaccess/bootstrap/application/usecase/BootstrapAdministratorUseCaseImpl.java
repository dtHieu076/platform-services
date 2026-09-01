package com.workflowplatform.core.identityaccess.bootstrap.application.usecase;

import com.workflowplatform.core.identityaccess.bootstrap.application.command.BootstrapAdministratorCommand;
import com.workflowplatform.core.identityaccess.bootstrap.application.port.in.BootstrapAdministratorUseCase;
import com.workflowplatform.core.identityaccess.bootstrap.application.view.BootstrapAdministratorView;
import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHashPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserRoleRepositoryPort;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class BootstrapAdministratorUseCaseImpl implements BootstrapAdministratorUseCase {

    private static final String PLATFORM_ADMIN_ROLE = "platform_admin";

    private final UserAccountRepositoryPort accounts;
    private final UserRoleRepositoryPort roles;
    private final PasswordHashPort passwordHash;
    private final Clock clock;

    public BootstrapAdministratorUseCaseImpl(
            UserAccountRepositoryPort accounts,
            UserRoleRepositoryPort roles,
            PasswordHashPort passwordHash,
            Clock clock
    ) {
        this.accounts = accounts;
        this.roles = roles;
        this.passwordHash = passwordHash;
        this.clock = clock;
    }

    @Override
    public BootstrapAdministratorView bootstrap(BootstrapAdministratorCommand command) {
        Instant now = clock.instant();

        UserAccount existing = accounts.findByEmail(command.email()).orElse(null);
        boolean created = existing == null;
        UserAccount account = existing;

        if (created) {
            account = UserAccount.createNew(
                    command.email(),
                    command.displayName(),
                    passwordHash.hash(command.configuredPassword()),
                    now
            );
            account = accounts.save(account);
        }

        UUID userId = account.id().value();
        boolean roleAdded = false;

        if (!roles.hasRole(userId, PLATFORM_ADMIN_ROLE)) {
            Set<String> currentRoles = new HashSet<>(roles.findRoleNamesByUserId(userId));
            currentRoles.add(PLATFORM_ADMIN_ROLE);
            roles.replaceRoles(userId, currentRoles);
            roleAdded = true;
        }

        return new BootstrapAdministratorView(
                userId,
                account.email().value(),
                created,
                roleAdded
        );
    }
}