package com.yourplatform.core.alert;

import com.yourplatform.core.alert.dto.AlertRuleResponse;
import com.yourplatform.core.alert.dto.CreateAlertRuleRequest;
import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Implements UC-56, CRUD for threshold-based alert rules. */
@Service
@RequiredArgsConstructor
public class AlertRuleServiceImpl implements AlertRuleService {

    private final AlertRuleRepository alertRuleRepository;
    private final NotificationChannelRepository notificationChannelRepository;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    @Transactional
    public AlertRuleResponse create(String environment, CreateAlertRuleRequest request) {
        // Step 1: resolve environment and verify the notification channel exists
        UUID environmentId = environmentResolver.resolve(environment);
        if (notificationChannelRepository.findById(request.getNotificationChannelId()).isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unknown notification channel");
        }

        // Step 2: persist the rule
        CurrentUser currentUser = authContextService.requireCurrentUser();
        AlertRuleEntity entity = new AlertRuleEntity();
        entity.setEnvironmentId(environmentId);
        entity.setName(request.getName());
        entity.setMetricType(request.getMetricType());
        entity.setThresholdOperator(request.getThresholdOperator());
        entity.setThresholdValue(request.getThresholdValue());
        entity.setWindowMinutes(request.getWindowMinutes());
        entity.setNotificationChannelId(request.getNotificationChannelId());
        entity.setOwnerTeamId(request.getOwnerTeamId());
        entity.setEnabled(true);
        entity.setCreatedBy(currentUser.getId());
        entity = alertRuleRepository.save(entity);

        return toResponse(entity);
    }

    @Override
    public PageResponse<AlertRuleResponse> list(String environment, Integer page, Integer pageSize) {
        // Step 1: resolve environment and scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: query and map
        var pageResult = alertRuleRepository.searchByEnvironmentAndScope(environmentId, scopeTeamIds, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    @Transactional
    public AlertRuleResponse update(String environment, UUID id, CreateAlertRuleRequest request) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        AlertRuleEntity entity = alertRuleRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Alert rule not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

        // Step 2: apply changes
        entity.setName(request.getName());
        entity.setMetricType(request.getMetricType());
        entity.setThresholdOperator(request.getThresholdOperator());
        entity.setThresholdValue(request.getThresholdValue());
        entity.setWindowMinutes(request.getWindowMinutes());
        entity.setNotificationChannelId(request.getNotificationChannelId());
        alertRuleRepository.save(entity);

        return toResponse(entity);
    }

    @Override
    @Transactional
    public void delete(String environment, UUID id) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        AlertRuleEntity entity = alertRuleRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Alert rule not found"));
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

        // Step 2: delete the rule
        alertRuleRepository.delete(entity);
    }

    private AlertRuleResponse toResponse(AlertRuleEntity entity) {
        AlertRuleResponse dto = new AlertRuleResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setMetricType(entity.getMetricType());
        dto.setThresholdOperator(entity.getThresholdOperator());
        dto.setThresholdValue(entity.getThresholdValue());
        dto.setWindowMinutes(entity.getWindowMinutes());
        dto.setNotificationChannelId(entity.getNotificationChannelId());
        dto.setEnabled(entity.getEnabled());
        return dto;
    }
}
