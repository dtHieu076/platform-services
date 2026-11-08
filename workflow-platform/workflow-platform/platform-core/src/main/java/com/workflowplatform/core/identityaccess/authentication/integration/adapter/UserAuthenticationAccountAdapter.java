package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserAuthenticationAccountAdapter implements AuthenticationAccountPort {

    private final UserRepository users;
    private final ClockPort clock;

    @Override
    public Optional<AccountInfo> findByEmail(String email) {
        if (email == null || email.isBlank())
            return Optional.empty();
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).map(this::toInfo);
    }

    @Override
    public Optional<AccountInfo> findById(UUID userId) {
        if (userId == null)
            return Optional.empty();
        return users.findById(userId).map(this::toInfo);
    }

    @Override
    public UUID createSsoAccount(String email, String displayName) {
        throw new UnsupportedOperationException("SSO_ACCOUNT_CREATION_NOT_IMPLEMENTED");
    }

    @Override
    public void markLogin(UUID userId, Instant now) {
        users.findById(userId)
                .ifPresent(
                        u -> {
                            u.markLogin(now);
                            users.save(u);
                        });
    }

    @Override
    public void markEmailVerified(UUID userId) {
        users.findById(userId)
                .ifPresent(
                        u -> {
                            u.verifyEmail(clock.now());
                            users.save(u);
                        });
    }

    private AccountInfo toInfo(UserEntity user) {
                return new AccountInfo(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getPasswordHash(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.getDeletedAt(),
                user.getEmailVerifiedAt(),
                user.getDefaultOrganizationId());
    }
}