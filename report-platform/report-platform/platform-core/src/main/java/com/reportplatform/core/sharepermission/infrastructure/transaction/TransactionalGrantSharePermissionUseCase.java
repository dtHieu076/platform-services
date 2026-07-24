package com.reportplatform.core.sharepermission.infrastructure.transaction;

import com.reportplatform.core.sharepermission.application.command.GrantSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.GrantSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalGrantSharePermissionUseCase implements GrantSharePermissionUseCase {
    private final GrantSharePermissionUseCase delegate;
    public TransactionalGrantSharePermissionUseCase(GrantSharePermissionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public SharePermissionView execute(GrantSharePermissionCommand c) { return delegate.execute(c); }
}
