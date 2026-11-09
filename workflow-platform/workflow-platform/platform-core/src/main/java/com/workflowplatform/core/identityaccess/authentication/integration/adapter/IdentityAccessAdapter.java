package com.workflowplatform.core.identityaccess.authentication.integration.adapter;

import com.workflowplatform.core.identityaccess.authentication.integration.port.IdentityAccessPort;
import com.workflowplatform.core.identityaccess.lookup.LookupContracts.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IdentityAccessAdapter implements IdentityAccessPort {

    private final UserRepository users;
    private final LookupService lookup;
    private final ClockPort clock;

    @Override
    public Optional<AccountInfo> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).map(this::toInfo);
    }

    @Override
    public Optional<AccountInfo> findById(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return users.findById(userId).map(this::toInfo);
    }

    @Override
    public void markLogin(UUID userId, Instant now) {
        users
                .findById(userId)
                .ifPresent(
                        u -> {
                            u.markLogin(now);
                            users.save(u);
                        });
    }

    @Override
    public void markEmailVerified(UUID userId) {
        users
                .findById(userId)
                .ifPresent(
                        u -> {
                            u.verifyEmail(clock.now());
                            users.save(u);
                        });
    }

    @Override
    public Set<String> rolesOf(UUID userId) {
        return lookup.findIdentityById(userId).map(IdentityResponse::roles).orElse(Set.of());
    }

    @Override
    public Set<UUID> teamIdsOf(UUID userId) {
        return lookup.findIdentityById(userId).map(IdentityResponse::teamScopeIds).orElse(Set.of());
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