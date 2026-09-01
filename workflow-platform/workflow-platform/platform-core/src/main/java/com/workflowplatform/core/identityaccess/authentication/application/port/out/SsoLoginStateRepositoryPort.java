package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.domain.model.SsoLoginState;
import java.time.Instant;
import java.util.Optional;

public interface SsoLoginStateRepositoryPort {
    void save(SsoLoginState state);
    Optional<SsoLoginState> findByState(String state);
    void deleteByState(String state);
    int deleteExpired(Instant now);
}
