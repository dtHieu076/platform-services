package com.workflowplatform.core.dashboard.infrastructure.transaction;

import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/** Read-only transaction decorator for the Dashboard overview use case. */
public final class TransactionalGetDashboardOverviewUseCase implements GetDashboardOverviewUseCase {

    private final GetDashboardOverviewUseCase delegate;

    public TransactionalGetDashboardOverviewUseCase(GetDashboardOverviewUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardOverviewView execute(GetDashboardOverviewQuery query) {
        return delegate.execute(Objects.requireNonNull(query, "query"));
    }
}