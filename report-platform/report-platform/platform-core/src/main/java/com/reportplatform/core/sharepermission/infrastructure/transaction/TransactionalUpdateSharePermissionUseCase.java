package com.reportplatform.core.sharepermission.infrastructure.transaction;

import com.reportplatform.core.sharepermission.application.command.UpdateSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.UpdateSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

public class TransactionalUpdateSharePermissionUseCase implements UpdateSharePermissionUseCase {
    private final UpdateSharePermissionUseCase delegate;
    public TransactionalUpdateSharePermissionUseCase(UpdateSharePermissionUseCase d) { this.delegate = Objects.requireNonNull(d); }
    @Override @Transactional
    public SharePermissionView execute(UpdateSharePermissionCommand c) { return delegate.execute(c); }
}
