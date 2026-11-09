package com.workflowplatform.core.identityaccess.authentication.web;

import com.workflowplatform.core.identityaccess.authentication.integration.port.IdentityAccessPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.JwtPort;
import com.workflowplatform.core.identityaccess.authentication.repository.RevokedTokenRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Bean dùng chung cho cả HTTP filter và WebSocket handshake interceptor.
 *
 * <p>Trách nhiệm: parse JWT → check expiry → check revocation → load account → guard active →
 * tạo {@link ActorPrincipal}. Không phụ thuộc servlet hay WebSocket.
 */
@Component
@RequiredArgsConstructor
public class JwtRequestAuthenticationResolver {

    private static final String ACTIVE_STATUS = "active";

    private final JwtPort jwt;
    private final RevokedTokenRepository revokedTokens;
    private final IdentityAccessPort identity;
    private final ClockPort clock;

    public Optional<ActorPrincipal> resolve(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String normalized = rawToken.trim();
        try {
            return jwt.parse(normalized)
                    .filter(
                            p -> p.userId() != null
                                    && p.expiresAt() != null
                                    && p.expiresAt().isAfter(clock.now()))
                    .filter(p -> !revokedTokens.existsByTokenHash(jwt.hash(normalized)))
                    .flatMap(
                            p -> identity
                                    .findById(p.userId())
                                    .map(a -> new ParsedAccount(p, a)))
                    .filter(pair -> isActive(pair.account()))
                    .map(
                            pair -> ActorPrincipal.user(
                                    pair.account().id(),
                                    pair.account().email(),
                                    pair.parsed().organizationId(),
                                    identity.rolesOf(pair.account().id()),
                                    identity.teamIdsOf(pair.account().id())));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    private static boolean isActive(IdentityAccessPort.AccountInfo account) {
        if (account == null || account.id() == null) {
            return false;
        }
        if (account.deletedAt() != null) {
            return false;
        }
        return account.status() != null
                && ACTIVE_STATUS.equals(account.status().trim().toLowerCase(Locale.ROOT));
    }

    private record ParsedAccount(
            JwtPort.ParsedToken parsed, IdentityAccessPort.AccountInfo account) {
    }
}