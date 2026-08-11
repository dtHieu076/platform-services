package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.sharepermission.application.command.GrantSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.GrantSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.DefinitionOwnershipPort;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionEventPublisher;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionRepository;
import com.reportplatform.core.sharepermission.application.port.out.TenantStatusLookupPort;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.exception.DefinitionNotOwnedException;
import com.reportplatform.core.sharepermission.domain.exception.DuplicateSharePermissionException;
import com.reportplatform.core.sharepermission.domain.exception.ExpiresAtInPastException;
import com.reportplatform.core.sharepermission.domain.exception.TenantNotActiveForShareException;
import com.reportplatform.core.sharepermission.domain.model.SharePermission;

import java.time.Clock;
import java.util.Objects;

public final class GrantSharePermissionUseCaseImpl implements GrantSharePermissionUseCase {

    private final SharePermissionRepository repository;
    private final DefinitionOwnershipPort ownershipPort;
    private final SharePermissionEventPublisher publisher;
    private final TenantStatusLookupPort tenantStatusLookup;
    private final Clock clock;

    public GrantSharePermissionUseCaseImpl(SharePermissionRepository r, DefinitionOwnershipPort o,
                                           SharePermissionEventPublisher p,
                                           TenantStatusLookupPort tenantStatusLookup, Clock clock) {
        this.repository = Objects.requireNonNull(r);
        this.ownershipPort = Objects.requireNonNull(o);
        this.publisher = Objects.requireNonNull(p);
        this.tenantStatusLookup = Objects.requireNonNull(tenantStatusLookup, "tenantStatusLookup");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public SharePermissionView execute(GrantSharePermissionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId owner = TenantId.of(cmd.ownerTenantId());
        TenantId grantee = TenantId.of(cmd.granteeTenantId());

        // [BD-4] chặn expiresAt quá khứ (null = vô hạn → bỏ qua).
        if (cmd.expiresAt() != null && !cmd.expiresAt().isAfter(clock.instant())) {
            throw new ExpiresAtInPastException();
        }

        // [S3] grantee phải ACTIVE.
        if (!tenantStatusLookup.isActive(grantee.value())) {
            throw new TenantNotActiveForShareException(grantee.value());
        }

        // [S5] owner phải thật sự sở hữu definition (cross-feature qua port).
        var actualOwner = ownershipPort.findOwnerTenantId(cmd.definitionId())
                .orElseThrow(() -> new DefinitionNotOwnedException(owner, cmd.definitionId()));
        if (!actualOwner.equals(owner.value())) {
            throw new DefinitionNotOwnedException(owner, cmd.definitionId());
        }

        // [S7] không cho grant khi đã có 1 ACTIVE cho cùng grantee+definition.
        if (repository.findActive(grantee, cmd.definitionId()).isPresent()) {
            throw new DuplicateSharePermissionException(grantee, cmd.definitionId());
        }

        // [S4] self-share → throw trong constructor.
        SharePermission permission = SharePermission.grant(owner, grantee, cmd.definitionId(),
                cmd.permissionType(), cmd.expiresAt());
        SharePermission saved = repository.save(permission);
        publisher.publishAll(saved.pullDomainEvents());   // audit SHARE_PERMISSION_GRANTED
        return SharePermissionViewFactory.of(saved);
    }
}
