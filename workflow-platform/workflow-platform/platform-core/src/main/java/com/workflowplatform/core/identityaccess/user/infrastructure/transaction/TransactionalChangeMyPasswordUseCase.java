package com.workflowplatform.core.identityaccess.user.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.user.application.command.ChangeMyPasswordCommand;
import com.workflowplatform.core.identityaccess.user.application.port.in.ChangeMyPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.view.PasswordChangeView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional Decorator cho Use Case tá»± Ä‘á»•i máº­t kháº©u cÃ¡ nhÃ¢n.
 */
public class TransactionalChangeMyPasswordUseCase implements ChangeMyPasswordUseCase {

    private final ChangeMyPasswordUseCase delegate;

    public TransactionalChangeMyPasswordUseCase(ChangeMyPasswordUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public PasswordChangeView execute(ChangeMyPasswordCommand command) {
        return delegate.execute(command);
    }
}
