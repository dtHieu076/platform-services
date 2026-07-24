package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.ChangePasswordCommand;
import com.reportplatform.core.admin.application.port.in.ChangePasswordUseCase;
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

    public ChangePasswordUseCaseImpl(AdminRepository r, PasswordHasher h) {
        this.repository = Objects.requireNonNull(r);
        this.hasher = Objects.requireNonNull(h);
    }

    @Override
    public void execute(ChangePasswordCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        AdminId id = AdminId.of(cmd.adminId());
        Admin admin = repository.findById(id).orElseThrow(() -> new AdminNotFoundException(id));

        if (!hasher.matches(cmd.currentRawPassword(), admin.passwordHash())) {
            throw new InvalidAdminCredentialsException();
        }
        PasswordHash newHash = hasher.hash(cmd.newRawPassword());
        admin.changePassword(newHash);
        repository.save(admin);
    }
}
