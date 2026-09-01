package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListAlertRulesUseCase;
import com.workflowplatform.core.notification.application.port.out.AlertRuleRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;

public final class ListAlertRulesHandler implements ListAlertRulesUseCase {
    private final AlertRuleRepositoryPort repository;
    public ListAlertRulesHandler(AlertRuleRepositoryPort repository) { this.repository = repository; }
    public AlertRulePageView execute(ListAlertRulesQuery query) { return repository.list(query); }
}
