package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.command.UpdateSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.UpdateSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.exception.SharePermissionNotFoundException;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.util.Objects;

public final class UpdateSharePermissionUseCaseImpl implements UpdateSharePermissionUseCase {

    private final SharePermissionRepository repository;
    private final SharePermissionEventPublisher publisher;

    public UpdateSharePermissionUseCaseImpl(SharePermissionRepository r, SharePermissionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public SharePermissionView execute(UpdateSharePermissionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        SharePermissionId id = SharePermissionId.of(cmd.permissionId());
        SharePermission p = repository.findById(id).orElseThrow(() -> new SharePermissionNotFoundException(id));
        p.changePermissionType(cmd.newPermissionType());
        SharePermission saved = repository.save(p);
        publisher.publishAll(saved.pullDomainEvents());
        return SharePermissionViewFactory.of(saved);
    }
}
