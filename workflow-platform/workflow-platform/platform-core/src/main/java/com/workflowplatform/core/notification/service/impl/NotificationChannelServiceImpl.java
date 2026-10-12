package com.workflowplatform.core.notification.service.impl;

import com.workflowplatform.core.notification.dto.request.CreateNotificationChannelRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.NotificationChannelPageResponse;
import com.workflowplatform.core.notification.dto.response.NotificationChannelResponse;
import com.workflowplatform.core.notification.entity.NotificationChannelEntity;
import com.workflowplatform.core.notification.integration.NotificationTimePort;
import com.workflowplatform.core.notification.mapper.NotificationMapper;
import com.workflowplatform.core.notification.policy.NotificationScopePolicy;
import com.workflowplatform.core.notification.repository.NotificationChannelRepository;
import com.workflowplatform.core.notification.service.NotificationChannelService;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationChannelServiceImpl implements NotificationChannelService {

  private final NotificationChannelRepository repo;
  private final NotificationTimePort time;
  private final NotificationScopePolicy scopePolicy;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public NotificationChannelResponse create(
      UUID environmentId, CreateNotificationChannelRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(request, "request");
    scopePolicy.requireEnvironment(environmentId);

    NotificationChannelEntity entity =
        NotificationChannelEntity.create(
            environmentId,
            request.name(),
            request.type(),
            request.config(),
            actor.id(),
            time.now());

    return NotificationMapper.toChannel(repo.save(entity));
  }

  // ============================================================
  // 2. DELETE
  // ============================================================

  @Override
  public void delete(UUID environmentId, UUID channelId) {
    scopePolicy.requireEnvironment(environmentId);
    repo.deleteById(channelId);
  }

  // ============================================================
  // 3. LIST
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public NotificationChannelPageResponse list(UUID environmentId, ListRequest request) {
    Objects.requireNonNull(request, "request");

    var page =
        repo.findByEnvironmentId(
            environmentId, PageRequest.of(request.safePage() - 1, request.safePageSize()));

    var items = page.getContent().stream().map(NotificationMapper::toChannel).toList();

    return new NotificationChannelPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }
}
