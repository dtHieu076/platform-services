package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.command.RevokeSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.RevokeSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.exception.SharePermissionNotFoundException;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.util.Objects;

public final class RevokeSharePermissionUseCaseImpl implements RevokeSharePermissionUseCase {

    private final SharePermissionRepository repository;
    private final SharePermissionEventPublisher publisher;

    public RevokeSharePermissionUseCaseImpl(SharePermissionRepository r, SharePermissionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public SharePermissionView execute(RevokeSharePermissionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        SharePermissionId id = SharePermissionId.of(cmd.permissionId());
        SharePermission p = repository.findById(id).orElseThrow(() -> new SharePermissionNotFoundException(id));
        p.revoke();
        SharePermission saved = repository.save(p);
        publisher.publishAll(saved.pullDomainEvents());
        return SharePermissionViewFactory.of(saved);
    }
}
