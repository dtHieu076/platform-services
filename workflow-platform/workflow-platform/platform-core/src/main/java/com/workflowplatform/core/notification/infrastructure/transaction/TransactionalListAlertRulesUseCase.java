package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.port.in.ListAlertRulesUseCase;
import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListAlertRulesUseCase implements ListAlertRulesUseCase {
    private final ListAlertRulesUseCase delegate;
    public TransactionalListAlertRulesUseCase(ListAlertRulesUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true)
    public AlertRulePageView execute(ListAlertRulesQuery query) { return delegate.execute(query); }
}
