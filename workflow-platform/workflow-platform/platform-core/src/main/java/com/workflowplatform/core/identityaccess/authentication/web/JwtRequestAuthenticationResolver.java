package com.workflowplatform.core.identityaccess.authentication.web;

import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtParserPort;
import com.workflowplatform.core.identityaccess.authentication.repository.RevokedTokenRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class JwtRequestAuthenticationResolver {

  private static final String ACTIVE_STATUS = "active";

  private final JwtParserPort tokenParser;
  private final RevokedTokenRepository revokedTokens;
  private final AuthenticationAccountPort accounts;
  private final AuthenticationAuthorizationPort authorization;
  private final ClockPort clock;

  public Optional<ActorPrincipal> resolve(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      return Optional.empty();
    }

    String normalized = rawToken.trim();

    return tokenParser
        .parse(normalized)
        .filter(
            p ->
                p.userId() != null
                    && p.expiresAt() != null
                    && p.expiresAt().isAfter(clock.now()))
        .filter(p -> !revokedTokens.existsByTokenHash(tokenParser.hash(normalized)))
        .flatMap(p -> accounts.findById(p.userId()))
        .filter(this::isActive)
        .map(
            account ->
                ActorPrincipal.user(
                    account.id(),
                    account.email(),
                    authorization.rolesOf(account.id()),
                    authorization.teamIdsOf(account.id())));
  }

  private boolean isActive(AuthenticationAccountPort.AccountInfo account) {
    if (account == null || account.id() == null) {
      return false;
    }
    if (account.deletedAt() != null) {
      return false;
    }
    return account.status() != null
        && ACTIVE_STATUS.equals(account.status().trim().toLowerCase(Locale.ROOT));
  }
}
