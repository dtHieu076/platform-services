package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.AlertRuleResponse;
import com.workflowplatform.core.alert.dto.CreateAlertRuleRequest;
import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation managing business logic for alert rules.
 */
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
                // Step 1: Resolve the current environment ID from the headers
                UUID environmentId = environmentResolver.resolve(environment);

                // Step 2: Extract the primary channel ID from the list payload
                UUID channelId = (request.getNotificationChannelIds() != null
                                && !request.getNotificationChannelIds().isEmpty())
                                                ? request.getNotificationChannelIds().get(0)
                                                : null;

                // Step 3: Validate the resolved notification channel exists
                if (channelId == null || notificationChannelRepository.findById(channelId).isEmpty()) {
                        throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                        "Unknown or missing notification channel");
                }

                // Step 4: Retrieve the authenticated user context
                CurrentUser currentUser = authContextService.requireCurrentUser();

                // Step 5: Instantiate and populate a new alert rule entity
                AlertRuleEntity entity = new AlertRuleEntity();
                entity.setEnvironmentId(environmentId);
                entity.setName(request.getName());
                entity.setMetricType(request.getMetricType());
                entity.setThresholdOperator(request.getComparisonOperator());
                entity.setThresholdValue(java.math.BigDecimal.valueOf(request.getThresholdValue()));
                entity.setWindowMinutes(request.getWindowMinutes());
                entity.setNotificationChannelId(channelId);
                entity.setOwnerTeamId(request.getOwnerTeamId());
                entity.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
                entity.setCreatedBy(currentUser.getId());

                // Step 6: Persist the populated entity into the database
                entity = alertRuleRepository.save(entity);

                // Step 7: Record the creation event to the system audit trail
                auditLogWriter.write(environmentId, "alert_rule.create", "alert_rule", entity.getId().toString(),
                                entity.getName(),
                                null, Map.of("metricType", entity.getMetricType(), "thresholdValue",
                                                entity.getThresholdValue()),
                                null);

                // Step 8: Map the saved entity to the standard response DTO
                return toResponse(entity);
        }

        @Override
        public PageResponse<AlertRuleResponse> list(String environment, Integer page, Integer pageSize) {
                // Step 1: Resolve the targeted environment context
                UUID environmentId = environmentResolver.resolve(environment);

                // Step 2: Retrieve the authenticated user and resolve scope-restricted teams
                CurrentUser currentUser = authContextService.requireCurrentUser();
                Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

                // Step 3: Fetch the paginated and filtered list from database
                var pageResult = alertRuleRepository.searchByEnvironmentAndScope(environmentId, scopeTeamIds,
                                PageRequest.of(page - 1, pageSize));

                // Step 4: Map the paged entities to the API-facing responses
                return PageResponse.fromPage(pageResult, this::toResponse);
        }

        @Override
        @Transactional
        public AlertRuleResponse update(String environment, UUID id, CreateAlertRuleRequest request) {
                // Step 1: Resolve the environment context
                UUID environmentId = environmentResolver.resolve(environment);

                // Step 2: Load the target alert rule entity or throw a validation exception
                AlertRuleEntity entity = alertRuleRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Alert rule not found"));

                // Step 3: Enforce ownership team scope check for the active user
                CurrentUser currentUser = authContextService.requireCurrentUser();
                scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

                // Step 4: Extract and validate the target notification channel ID
                UUID channelId = (request.getNotificationChannelIds() != null
                                && !request.getNotificationChannelIds().isEmpty())
                                                ? request.getNotificationChannelIds().get(0)
                                                : null;

                if (channelId == null || notificationChannelRepository.findById(channelId).isEmpty()) {
                        throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                        "Unknown or missing notification channel");
                }

                // Step 5: Capture the current entity snapshot for audit recording
                Map<String, Object> beforeState = Map.of(
                                "name", entity.getName(),
                                "thresholdOperator", entity.getThresholdOperator(),
                                "thresholdValue", entity.getThresholdValue(),
                                "windowMinutes", entity.getWindowMinutes());

                // Step 6: Map modified payload changes to the existing entity
                entity.setName(request.getName());
                entity.setMetricType(request.getMetricType());
                entity.setThresholdOperator(request.getComparisonOperator());
                entity.setThresholdValue(java.math.BigDecimal.valueOf(request.getThresholdValue()));
                entity.setWindowMinutes(request.getWindowMinutes());
                entity.setNotificationChannelId(channelId);
                entity.setOwnerTeamId(request.getOwnerTeamId());
                if (request.getEnabled() != null) {
                        entity.setEnabled(request.getEnabled());
                }

                // Step 7: Persist changes back to the database
                alertRuleRepository.save(entity);

                // Step 8: Log the update event into the system audit trail
                auditLogWriter.write(environmentId, "alert_rule.update", "alert_rule", entity.getId().toString(),
                                entity.getName(),
                                beforeState,
                                Map.of("name", entity.getName(), "thresholdValue", entity.getThresholdValue()), null);

                // Step 9: Return the mapped updated response DTO
                return toResponse(entity);
        }

        @Override
        @Transactional
        public void delete(String environment, UUID id) {
                // Step 1: Resolve the targeted environment context
                UUID environmentId = environmentResolver.resolve(environment);

                // Step 2: Load the alert rule or fail if missing
                AlertRuleEntity entity = alertRuleRepository.findByIdAndEnvironmentId(id, environmentId)
                                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR,
                                                "Alert rule not found"));

                // Step 3: Enforce ownership team scope check
                CurrentUser currentUser = authContextService.requireCurrentUser();
                scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

                // Step 4: Execute hard-deletion of the entity
                alertRuleRepository.delete(entity);

                // Step 5: Record the deletion event in the system audit trail
                auditLogWriter.write(environmentId, "alert_rule.delete", "alert_rule", id.toString(), entity.getName(),
                                Map.of("name", entity.getName()), null, null);
        }

        private AlertRuleResponse toResponse(AlertRuleEntity entity) {
                // Step 1: Map fields from entity to standard response DTO
                AlertRuleResponse dto = new AlertRuleResponse();
                dto.setId(entity.getId());
                dto.setName(entity.getName());
                dto.setMetricType(entity.getMetricType());
                dto.setComparisonOperator(entity.getThresholdOperator());
                dto.setThresholdValue(
                                entity.getThresholdValue() != null ? entity.getThresholdValue().doubleValue() : null);
                dto.setWindowMinutes(entity.getWindowMinutes());

                // Step 2: Pack single channel value into a List to conform to API
                // specifications
                dto.setNotificationChannelIds(entity.getNotificationChannelId() != null
                                ? List.of(entity.getNotificationChannelId())
                                : List.of());

                // Step 3: Read state utilizing Boolean isEnabled getter
                dto.setEnabled(entity.isEnabled());
                dto.setCreatedAt(entity.getCreatedAt());
                return dto;
        }
}