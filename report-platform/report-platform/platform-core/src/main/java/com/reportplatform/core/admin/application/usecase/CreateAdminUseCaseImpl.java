package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.CreateAdminCommand;
import com.reportplatform.core.admin.application.port.in.CreateAdminUseCase;
import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.PasswordHasher;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.domain.exception.DuplicateAdminUsernameException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.PasswordHash;
import com.reportplatform.core.admin.domain.model.Username;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.util.Objects;

public final class CreateAdminUseCaseImpl implements CreateAdminUseCase {
    private final AdminRepository repository;
    private final AdminEventPublisher publisher;
    private final PasswordHasher hasher;
    public CreateAdminUseCaseImpl(AdminRepository r, AdminEventPublisher p, PasswordHasher h) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.hasher = Objects.requireNonNull(h);
    }
    @Override
    public AdminView execute(CreateAdminCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        Username u = Username.of(cmd.username());
        // Trùng username
        if (repository.existsByUsername(u)) {
            throw new DuplicateAdminUsernameException(u);
        }
        PasswordHash hash = hasher.hash(cmd.rawPassword());
        TenantId tenantId = cmd.tenantId() == null ? null : TenantId.of(cmd.tenantId());
        Admin admin = Admin.create(u, cmd.displayName(), hash, cmd.role(), tenantId);
        Admin saved = repository.save(admin);
        publisher.publishAll(saved.pullDomainEvents());
        return AdminViewFactory.of(saved);
    }
}
