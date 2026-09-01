package com.workflowplatform.core.identityaccess.authentication.application.port.out;

import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.LoginFailureWindow;
import java.time.Instant;

public interface LoginFailureRepositoryPort {
    LoginFailureWindow currentWindow(String email, Instant now);

    int recordFailure(String email, String ipAddress, Instant now);

    void clearFailures(String email);

    int unlockExpired(Instant now);
}
