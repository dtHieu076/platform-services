package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthenticationAccountRepositoryPort {
    Optional<AuthenticationAccountView> findByEmail(String email);

    Optional<AuthenticationAccountView> findById(UUID userId);

    UUID createSsoAccount(String email, String displayName, Instant now);

    void markLogin(UUID userId, Instant now);
}
