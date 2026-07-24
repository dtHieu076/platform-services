package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.LoginCommand;
import com.reportplatform.core.admin.application.port.in.LoginUseCase;
import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.JwtIssuer;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.application.view.LoginResultView;
import com.reportplatform.core.admin.domain.exception.InvalidAdminCredentialsException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.Username;

import java.util.Objects;

public final class LoginUseCaseImpl implements LoginUseCase {

    private final AdminRepository repository;
    private final PasswordHasher hasher;
    private final JwtIssuer jwt;
    private final AdminEventPublisher publisher;

    public LoginUseCaseImpl(AdminRepository r, PasswordHasher h, JwtIssuer j, AdminEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
        this.jwt = Objects.requireNonNull(j);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public LoginResultView execute(LoginCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Username u = Username.of(cmd.username());

        Admin admin = repository.findByUsername(u)
                .orElseThrow(InvalidAdminCredentialsException::new);

        boolean matched = hasher.matches(cmd.rawPassword(), admin.passwordHash());
        try {
            admin.tryLogin(matched);      // aggregate mutate + emit event
        } finally {
            // luôn save để lưu failedAttempts / status kể cả khi throw
            repository.save(admin);
            publisher.publishAll(admin.pullDomainEvents());
        }

        JwtIssuer.IssuedToken token = jwt.issue(admin.id(), admin.username(), admin.role());
        return new LoginResultView(
                admin.id().value(),
                admin.username().value(),
                admin.role(),
                token.accessToken(),
                token.expiresAt()
        );
    }
}
