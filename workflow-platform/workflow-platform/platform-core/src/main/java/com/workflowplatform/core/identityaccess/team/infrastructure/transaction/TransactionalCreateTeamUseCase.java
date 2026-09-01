package com.workflowplatform.core.identityaccess.team.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.team.application.command.CreateTeamCommand;
import com.workflowplatform.core.identityaccess.team.application.port.in.CreateTeamUseCase;
import com.workflowplatform.core.identityaccess.team.application.view.TeamDetailView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateTeamUseCase implements CreateTeamUseCase {

    private final CreateTeamUseCase delegate;

    public TransactionalCreateTeamUseCase(CreateTeamUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public TeamDetailView execute(CreateTeamCommand input) {
        return delegate.execute(input);
    }
}
