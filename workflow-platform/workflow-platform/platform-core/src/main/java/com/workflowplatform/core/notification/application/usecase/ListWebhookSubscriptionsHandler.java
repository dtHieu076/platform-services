package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListWebhookSubscriptionsUseCase;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListWebhookSubscriptionsHandler implements ListWebhookSubscriptionsUseCase {
  private final WebhookSubscriptionRepositoryPort repository;

  @Override
  public WebhookSubscriptionPageView execute(ListWebhookSubscriptionsQuery query) {
    return repository.list(query);
  }
}
