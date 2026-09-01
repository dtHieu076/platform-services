package com.workflowplatform.core.identityaccess.user.application.port.out;

import com.workflowplatform.core.identityaccess.user.domain.model.UserAccount;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepositoryPort {
    boolean existsByEmail(String email);
    Optional<UserAccount> findById(UUID userId);
    Optional<UserAccount> findByEmail(String email);
    UserAccount save(UserAccount user);
}
