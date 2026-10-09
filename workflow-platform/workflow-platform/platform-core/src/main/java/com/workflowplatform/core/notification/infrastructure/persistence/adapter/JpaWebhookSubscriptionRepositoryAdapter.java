package com.workflowplatform.core.notification.infrastructure.persistence.adapter;

import com.workflowplatform.core.notification.application.mapper.WebhookSubscriptionViewMapper;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;
import com.workflowplatform.core.notification.domain.model.WebhookSubscription;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.WebhookSubscriptionJpaMapper;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.WebhookSubscriptionSpringDataRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaWebhookSubscriptionRepositoryAdapter
    implements WebhookSubscriptionRepositoryPort {

  private final WebhookSubscriptionSpringDataRepository repository;
  private final WebhookSubscriptionJpaMapper mapper;
  private final WebhookSubscriptionViewMapper viewMapper;

  public WebhookSubscription save(WebhookSubscription subscription) {
    return mapper.toDomain(repository.save(mapper.toEntity(subscription)));
  }

  public Optional<WebhookSubscription> findById(UUID id) {
    return repository.findById(id).map(mapper::toDomain);
  }

  public List<WebhookSubscription> findActiveByEventType(UUID environmentId, String eventType) {
    return repository.findAll().stream()
        .map(mapper::toDomain)
        .filter(
            s ->
                s.environmentId().equals(environmentId)
                    && s.active()
                    && s.eventTypes().stream().anyMatch(e -> e.value().equals(eventType)))
        .toList();
  }

  public void delete(UUID id) {
    repository.deleteById(id);
  }

  public WebhookSubscriptionPageView list(ListWebhookSubscriptionsQuery query) {
    var p =
        repository.findAll(
            PageRequest.of(Math.max(0, query.page() - 1), Math.max(1, query.pageSize())));
    return new WebhookSubscriptionPageView(
        p.stream().map(mapper::toDomain).map(viewMapper::toView).toList(),
        p.getTotalElements(),
        query.page(),
        query.pageSize());
  }
}
