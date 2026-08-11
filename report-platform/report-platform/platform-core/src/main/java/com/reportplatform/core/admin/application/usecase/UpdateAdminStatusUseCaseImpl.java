package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.UpdateAdminStatusCommand;
import com.reportplatform.core.admin.application.port.in.UpdateAdminStatusUseCase;
import com.reportplatform.core.admin.application.port.out.AdminEventPublisher;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.port.out.CurrentAdminProvider;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.domain.exception.AdminNotFoundException;
import com.reportplatform.core.admin.domain.exception.AdminSelfDisableNotAllowedException;
import com.reportplatform.core.admin.domain.exception.LastActiveSuperAdminException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminRole;
import com.reportplatform.core.admin.domain.model.AdminStatus;

import java.util.Objects;
import java.util.UUID;

public final class UpdateAdminStatusUseCaseImpl implements UpdateAdminStatusUseCase {

    private final AdminRepository repository;
    private final AdminEventPublisher publisher;
    private final CurrentAdminProvider currentAdminProvider;

    public UpdateAdminStatusUseCaseImpl(AdminRepository repository,
            AdminEventPublisher publisher,
            CurrentAdminProvider currentAdminProvider) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.currentAdminProvider = Objects.requireNonNull(currentAdminProvider, "currentAdminProvider");
    }

    @Override
    public AdminView execute(UpdateAdminStatusCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        AdminId id = AdminId.of(cmd.adminId());
        Admin admin = repository.findById(id).orElseThrow(() -> new AdminNotFoundException(id));

        switch (cmd.newStatus()) {
            case DISABLED -> {
                // G4a: không tự disable chính mình
                UUID actorId = currentAdminProvider.currentAdminId();
                if (admin.id().value().equals(actorId)) {
                    throw new AdminSelfDisableNotAllowedException(id);
                }
                // G4b: không disable SUPER_ADMIN ACTIVE cuối cùng
                if (admin.role() == AdminRole.SUPER_ADMIN
                        && admin.status() == AdminStatus.ACTIVE
                        && repository.countActiveByRole(AdminRole.SUPER_ADMIN) <= 1) {
                    throw new LastActiveSuperAdminException(id);
                }
                admin.disable();
            }
            case ACTIVE   -> admin.unlock();
            case LOCKED   -> throw new IllegalArgumentException(
                    "LOCKED is a system-set status, not settable via API");
        }

        Admin saved = repository.save(admin);
        publisher.publishAll(saved.pullDomainEvents());
        return AdminViewFactory.of(saved);
    }
}
