package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.CleanupExpiredAuthenticationStateCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.CleanupExpiredAuthenticationStateUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;

public final class CleanupExpiredAuthenticationStateHandler implements CleanupExpiredAuthenticationStateUseCase { private final RevokedTokenRepositoryPort revoked; private final SsoLoginStateRepositoryPort states; private final LoginFailureRepositoryPort failures; public CleanupExpiredAuthenticationStateHandler(RevokedTokenRepositoryPort revoked, SsoLoginStateRepositoryPort states, LoginFailureRepositoryPort failures) { this.revoked=revoked; this.states=states; this.failures=failures; } public Void execute(CleanupExpiredAuthenticationStateCommand command) { revoked.deleteExpired(command.now()); states.deleteExpired(command.now()); failures.unlockExpired(command.now()); return null; } }
