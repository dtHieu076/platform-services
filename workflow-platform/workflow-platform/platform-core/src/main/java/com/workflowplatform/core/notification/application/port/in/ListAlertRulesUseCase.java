package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;

public interface ListAlertRulesUseCase {
    AlertRulePageView execute(ListAlertRulesQuery query);
}
