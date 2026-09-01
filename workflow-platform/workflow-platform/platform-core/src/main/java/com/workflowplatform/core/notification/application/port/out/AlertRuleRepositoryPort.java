package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;
import com.workflowplatform.core.notification.domain.model.AlertRule;
import java.util.Optional;
import java.util.UUID;

public interface AlertRuleRepositoryPort {
    AlertRule save(AlertRule rule);
    Optional<AlertRule> findById(UUID id);
    void delete(UUID id);
    AlertRulePageView list(ListAlertRulesQuery query);
}
