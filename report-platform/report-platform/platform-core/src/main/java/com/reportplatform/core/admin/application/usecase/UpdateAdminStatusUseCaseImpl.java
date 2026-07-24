package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.command.UpdateAdminStatusCommand;
import com.reportplatform.core.admin.application.port.in.UpdateAdminStatusUseCase;
import com.reportplatform.core.admin.application.port.out.AdminRepository;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.domain.exception.AdminNotFoundException;
import com.reportplatform.core.admin.domain.model.Admin;
import com.reportplatform.core.admin.domain.model.AdminId;
import com.reportplatform.core.admin.domain.model.AdminStatus;

import java.util.Objects;

public final class UpdateAdminStatusUseCaseImpl implements UpdateAdminStatusUseCase {

    private final AdminRepository repository;

    public UpdateAdminStatusUseCaseImpl(AdminRepository r) {
        this.repository = Objects.requireNonNull(r);
    }

    @Override
    public AdminView execute(UpdateAdminStatusCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        AdminId id = AdminId.of(cmd.adminId());
        Admin admin = repository.findById(id).orElseThrow(() -> new AdminNotFoundException(id));

        switch (cmd.newStatus()) {
            case DISABLED -> admin.disable();
            case ACTIVE   -> admin.unlock();
            case LOCKED   -> throw new IllegalArgumentException(
                    "LOCKED is a system-set status, not settable via API");
        }
        Admin saved = repository.save(admin);
        return AdminViewFactory.of(saved);
    }

    // guard duplicate imports
    @SuppressWarnings("unused")
    private static void refAdminStatus() { AdminStatus s = AdminStatus.ACTIVE; }
}
