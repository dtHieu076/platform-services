package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.application.command.GrantSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.GrantSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.DefinitionOwnershipPort;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.exception.DefinitionNotOwnedException;
import com.reportplatform.core.sharepermission.domain.exception.DuplicateSharePermissionException;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;

import java.util.Objects;
import java.util.UUID;

public final class GrantSharePermissionUseCaseImpl implements GrantSharePermissionUseCase {

    private final SharePermissionRepository repository;
    private final DefinitionOwnershipPort ownershipPort;
    private final SharePermissionEventPublisher publisher;

    public GrantSharePermissionUseCaseImpl(SharePermissionRepository r, DefinitionOwnershipPort o,
                                           SharePermissionEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.ownershipPort = Objects.requireNonNull(o);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public SharePermissionView execute(GrantSharePermissionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId owner = TenantId.of(cmd.ownerTenantId());
        TenantId grantee = TenantId.of(cmd.granteeTenantId());

        // 1. Verify owner thật sự sở hữu definition — cross-feature qua port.
        UUID actualOwner = ownershipPort.findOwnerTenantId(cmd.definitionId())
                .orElseThrow(() -> new DefinitionNotOwnedException(owner, cmd.definitionId()));
        if (!actualOwner.equals(owner.value())) {
            throw new DefinitionNotOwnedException(owner, cmd.definitionId());
        }

        // 2. Duplicate check — không cho grant khi đã có 1 ACTIVE cho cùng grantee+definition.
        if (repository.findActive(grantee, cmd.definitionId()).isPresent()) {
            throw new DuplicateSharePermissionException(grantee, cmd.definitionId());
        }

        // 3. Tạo aggregate — self-share sẽ throw ngay trong constructor.
        SharePermission permission = SharePermission.grant(owner, grantee, cmd.definitionId(),
                cmd.permissionType());
        SharePermission saved = repository.save(permission);
        publisher.publishAll(saved.pullDomainEvents());
        return SharePermissionViewFactory.of(saved);
    }
}
