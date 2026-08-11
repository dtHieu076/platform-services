package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.ChangePasswordCommand;
import com.reportplatform.core.admin.application.port.in.ChangePasswordUseCase;
import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.domain.exception.AdminNotFoundException;
import com.reportplatform.core.admin.domain.exception.InvalidAdminCredentialsException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.PasswordHash;

import java.util.Objects;

public final class ChangePasswordUseCaseImpl implements ChangePasswordUseCase {

    private final AdminRepository repository;
    private final PasswordHasher hasher;
    private final AdminEventPublisher publisher;

    public ChangePasswordUseCaseImpl(AdminRepository r, PasswordHasher h, AdminEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public void execute(ChangePasswordCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        AdminId id = AdminId.of(cmd.adminId());
        Admin admin = repository.findById(id).orElseThrow(() -> new AdminNotFoundException(id));

        if (!hasher.matches(cmd.currentRawPassword(), admin.passwordHash())) {
            throw new InvalidAdminCredentialsException(); // sai pass cũ → không đổi, không audit
        }
        PasswordHash newHash = hasher.hash(cmd.newRawPassword());
        admin.changePassword(newHash);
        Admin saved = repository.save(admin);

        publisher.publishAll(saved.pullDomainEvents());
    }
}