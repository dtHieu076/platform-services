package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.command.AdminResetUserPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.AdminResetUserPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordResetView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional Decorator cho Use Case Admin thiết lập lại mật khẩu người dùng.
 */
public final class TransactionalAdminResetUserPasswordUseCase implements AdminResetUserPasswordUseCase {

    private final AdminResetUserPasswordUseCase delegate;

    public TransactionalAdminResetUserPasswordUseCase(AdminResetUserPasswordUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public PasswordResetView execute(AdminResetUserPasswordCommand command) {
        return delegate.execute(command);
    }
}
