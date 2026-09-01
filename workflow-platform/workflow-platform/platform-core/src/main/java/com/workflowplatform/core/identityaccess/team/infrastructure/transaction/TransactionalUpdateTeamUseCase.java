package com.workflowplatform.core.identityaccess.team.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.team.application.command.UpdateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.port.in.UpdateTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateTeamUseCase implements UpdateTeamUseCase {

    private final UpdateTeamUseCase delegate;

    public TransactionalUpdateTeamUseCase(UpdateTeamUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public TeamDetailView execute(UpdateTeamCommand input) {
        return delegate.execute(input);
    }
}
