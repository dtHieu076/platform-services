package com.workflowplatform.core.identityaccess.authentication.infrastructure.integration.user;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import com.workflowplatform.core.identityaccess.user.application.port.out.UserAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter triển khai AuthenticationAccountRepositoryPort, làm cầu nối truy vấn thực thể người dùng từ Module User.
 */
public final class UserAuthenticationAccountAdapter implements AuthenticationAccountRepositoryPort {

    private final UserAccountRepositoryPort users;

    public UserAuthenticationAccountAdapter(UserAccountRepositoryPort users) {
        this.users = Objects.requireNonNull(users, "users");
    }

    @Override
    public Optional<AuthenticationAccountView> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        return users.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
                .map(this::toView);
    }

    @Override
    public Optional<AuthenticationAccountView> findById(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }

        return users.findById(userId)
                .map(this::toView);
    }

    @Override
    public UUID createSsoAccount(String email, String displayName, Instant now) {
        throw new UnsupportedOperationException("SSO_ACCOUNT_CREATION_NOT_IMPLEMENTED_IN_LOCAL_LOGIN");
    }

    @Override
    public void markLogin(UUID userId, Instant now) {
        users.findById(userId)
                .map(user -> user.markLogin(now))
                .map(users::save)
                .orElseThrow(() -> new IllegalStateException("USER_NOT_FOUND"));
    }

    private AuthenticationAccountView toView(UserAccount user) {
        return new AuthenticationAccountView(
                user.id().value(),
                user.email().value(),
                user.displayName().value(),
                user.passwordHash().value(),
                user.status().dbValue(),
                user.mustChangePassword(),
                user.deletedAt()
        );
    }
}