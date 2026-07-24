package com.reportplatform.core.sharepermission.infrastructure.transaction;

import com.reportplatform.core.sharepermission.application.command.RevokeSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.RevokeSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalRevokeSharePermissionUseCase implements RevokeSharePermissionUseCase {
    private final RevokeSharePermissionUseCase delegate;
    public TransactionalRevokeSharePermissionUseCase(RevokeSharePermissionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public SharePermissionView execute(RevokeSharePermissionCommand c) { return delegate.execute(c); }
}
