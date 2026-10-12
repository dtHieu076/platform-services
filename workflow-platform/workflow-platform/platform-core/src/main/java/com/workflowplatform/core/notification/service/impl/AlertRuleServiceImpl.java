package com.workflowplatform.core.notification.service.impl;

import com.workflowplatform.core.notification.dto.request.CreateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.request.UpdateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.response.AlertRulePageResponse;
import com.workflowplatform.core.notification.dto.response.AlertRuleResponse;
import com.workflowplatform.core.notification.entity.AlertRuleEntity;
import com.workflowplatform.core.notification.integration.NotificationTimePort;
import com.workflowplatform.core.notification.mapper.NotificationMapper;
import com.workflowplatform.core.notification.policy.NotificationScopePolicy;
import com.workflowplatform.core.notification.repository.AlertRuleRepository;
import com.workflowplatform.core.notification.service.AlertRuleService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AlertRuleServiceImpl implements AlertRuleService {

  private final AlertRuleRepository repo;
  private final NotificationTimePort time;
  private final NotificationScopePolicy scopePolicy;

  // ============================================================
  // 1. CREATE
  // ============================================================

  @Override
  public AlertRuleResponse create(
      UUID environmentId, CreateAlertRuleRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(request, "request");

    scopePolicy.requireEnvironment(environmentId);
    scopePolicy.requireTeamScope(
        request.ownerTeamId(), actor.isPlatformAdmin(), actor.teamScopeIds());

    UUID actorId = actor.id();

    AlertRuleEntity entity =
        AlertRuleEntity.create(
            null,
            environmentId,
            request.name(),
            request.metricType(),
            request.comparisonOperator(),
            request.thresholdValue(),
            request.windowMinutes(),
            request.ownerTeamId(),
            request.primaryChannelId(),
            request.extraFilters(),
            !Boolean.FALSE.equals(request.enabled()),
            actorId,
            time.now());

    return NotificationMapper.toAlertRule(repo.save(entity));
  }

  // ============================================================
  // 2. UPDATE
  // ============================================================

  @Override
  public AlertRuleResponse update(
      UUID environmentId, UUID alertRuleId, UpdateAlertRuleRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(request, "request");

    AlertRuleEntity existing =
        repo.findById(alertRuleId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Alert rule not found"));

    scopePolicy.requireTeamScope(
        request.ownerTeamId(), actor.isPlatformAdmin(), actor.teamScopeIds());

    UUID actorId = actor.id();
    Instant now = time.now();

    // Giữ id + createdBy + createdAt — dùng factory create để validate
    AlertRuleEntity updated =
        AlertRuleEntity.create(
            alertRuleId,
            environmentId,
            request.name(),
            request.metricType(),
            request.comparisonOperator(),
            request.thresholdValue(),
            request.windowMinutes(),
            request.ownerTeamId(),
            request.notificationChannelIds().isEmpty()
                ? existing.getNotificationChannelId()
                : request.notificationChannelIds().get(0),
            request.extraFilters(),
            !Boolean.FALSE.equals(request.enabled()),
            existing.getCreatedBy(),
            now);

    return NotificationMapper.toAlertRule(repo.save(updated));
  }

  // ============================================================
  // 3. DELETE
  // ============================================================

  @Override
  public void delete(UUID environmentId, UUID alertRuleId) {
    scopePolicy.requireEnvironment(environmentId);
    repo.deleteById(alertRuleId);
  }

  // ============================================================
  // 4. LIST
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public AlertRulePageResponse list(UUID environmentId, ListRequest request) {
    Objects.requireNonNull(request, "request");

    var page =
        repo.findByEnvironmentId(
            environmentId, PageRequest.of(request.safePage() - 1, request.safePageSize()));

    var items = page.getContent().stream().map(NotificationMapper::toAlertRule).toList();

    return new AlertRulePageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }
}
