package com.workflowplatform.core.identityaccess.team.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.team.application.command.DeleteTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.port.in.DeleteTeamUseCase;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeleteTeamUseCase implements DeleteTeamUseCase {

    private final DeleteTeamUseCase delegate;

    public TransactionalDeleteTeamUseCase(DeleteTeamUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public Void execute(DeleteTeamCommand input) {
        return delegate.execute(input);
    }
}
