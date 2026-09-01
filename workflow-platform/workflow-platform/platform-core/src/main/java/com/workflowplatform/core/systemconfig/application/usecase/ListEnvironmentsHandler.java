package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import java.util.List;

public final class ListEnvironmentsHandler implements ListEnvironmentsUseCase {
    private final ListEnvironmentsUseCase delegate;

    public ListEnvironmentsHandler(ListEnvironmentsUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<EnvironmentView> execute() {
        return delegate.execute();
    }
}
