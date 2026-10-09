package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListAlertRulesUseCase;
import com.workflowplatform.core.notification.application.port.out.AlertRuleRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListAlertRulesHandler implements ListAlertRulesUseCase {
  private final AlertRuleRepositoryPort repository;

  public AlertRulePageView execute(ListAlertRulesQuery query) {
    return repository.list(query);
  }
}
