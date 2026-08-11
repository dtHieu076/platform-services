package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.LoginCommand;
import com.reportplatform.core.admin.application.port.in.LoginUseCase;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.AdminSecurityStateRecorder;
import com.reportplatform.core.admin.application.port.out.JwtIssuer;
import com.reportplatform.core.admin.application.port.out.LockoutPolicyPort;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.application.view.LoginResultView;
import com.reportplatform.core.admin.domain.exception.AdminTenantAssignmentRequiredException;
import com.reportplatform.core.admin.domain.exception.InvalidAdminCredentialsException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.LockoutPolicy;
import com.reportplatform.core.admin.domain.model.Username;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class LoginUseCaseImpl implements LoginUseCase {
    private final AdminRepository repository;
    private final PasswordHasher hasher;
    private final JwtIssuer jwt;
    private final LockoutPolicyPort lockoutPolicyPort;
    private final AdminSecurityStateRecorder recorder;
    private final Clock clock;
    public LoginUseCaseImpl(AdminRepository repository, PasswordHasher hasher, JwtIssuer jwt,
            LockoutPolicyPort lockoutPolicyPort,
            AdminSecurityStateRecorder recorder, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.hasher = Objects.requireNonNull(hasher, "hasher");
        this.jwt = Objects.requireNonNull(jwt, "jwt");
        this.lockoutPolicyPort = Objects.requireNonNull(lockoutPolicyPort, "lockoutPolicyPort");
        this.recorder = Objects.requireNonNull(recorder, "recorder");
        this.clock = Objects.requireNonNull(clock, "clock");
    }
    @Override
    public LoginResultView execute(LoginCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Username u = Username.of(cmd.username());
        Admin admin = repository.findByUsername(u)
                .orElseThrow(InvalidAdminCredentialsException::new);
        boolean matched = hasher.matches(cmd.rawPassword(), admin.passwordHash());
        Instant now = clock.instant();
        LockoutPolicy policy = lockoutPolicyPort.current();
        try {
            admin.applyLoginAttempt(matched, now, policy);
        } finally {
            recorder.record(admin);
        }
        if (admin.role() != AdminRole.SUPER_ADMIN && admin.tenantId() == null) {
            throw new AdminTenantAssignmentRequiredException(admin.id());
        }
        JwtIssuer.IssuedToken token = jwt.issue(
                admin.id(), admin.username(), admin.role(), admin.tenantId());
        return new LoginResultView(
                admin.id().value(),
                admin.username().value(),
                admin.role(),
                admin.tenantId() == null ? null : admin.tenantId().value(),
                token.accessToken(),
                token.expiresAt()
        );
    }
}
