package com.workflowplatform.core.integration.service.impl;

import com.workflowplatform.core.integration.dto.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.dto.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.dto.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.response.ServiceResponse;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.entity.enums.CommunicationMode;
import com.workflowplatform.core.integration.integration.IntegrationAuditPort;
import com.workflowplatform.core.integration.integration.TeamLookupPort;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.repository.ServiceCredentialRepository;
import com.workflowplatform.core.integration.repository.ServiceHealthCheckRepository;
import com.workflowplatform.core.integration.repository.ServiceProcessPermissionRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.service.ServiceCommandService;
import com.workflowplatform.core.integration.service.ServiceQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ServiceCommandServiceImpl implements ServiceCommandService {

  private final ServiceRepository services;
  private final ServiceCredentialRepository credentials;
  private final ServiceHealthCheckRepository healthChecks;
  private final ServiceProcessPermissionRepository processPermissions;
  private final ServiceTopicPermissionRepository topicPermissions;

  private final TeamLookupPort teams;
  private final IntegrationAuditPort audit;
  private final ServiceQueryService queryService;
  private final ClockPort clock;

  // ============================================================
  // 1. REGISTER
  // ============================================================

  @Override
  public ServiceResponse register(
      UUID environmentId,
      RegisterServiceRequest request,
      UUID actorId,
      String ipAddress,
      String userAgent) {

    Objects.requireNonNull(request, "request");

    // 1. Unique check (cross-aggregate lookup)
    boolean exists =
        services.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, request.serviceId());
    if (exists) {
      throw BusinessException.of(
          ErrorCode.SERVICE_ID_ALREADY_EXISTS, "Service ID đã tồn tại trong environment hiện tại");
    }

    // 2. Owner team phải tồn tại
    if (request.ownerTeamId() == null || !teams.exists(request.ownerTeamId())) {
      throw BusinessException.of(
          ErrorCode.TEAM_NOT_FOUND, "Owner Team không tồn tại hoặc không còn hợp lệ");
    }

    // 3. Communication mode validate (entity factory sẽ validate transport config)
    CommunicationMode mode = CommunicationMode.from(request.communicationMode());

    // 4. Create entity (validate transport + load limits ở factory)
    var transport = request.transportConfiguration();
    var loadLimits = request.loadLimits();

    ServiceEntity entity =
        ServiceEntity.create(
            environmentId,
            request.serviceId(),
            request.displayName(),
            request.description(),
            request.ownerTeamId(),
            mode,
            transport == null ? null : transport.commandTopic(),
            transport == null ? null : transport.resultTopic(),
            loadLimits == null ? null : loadLimits.maxConcurrentTasks(),
            loadLimits == null ? null : loadLimits.maxTasksPerSecond(),
            actorId,
            clock.now());

    ServiceEntity saved = services.save(entity);

    // 5. Audit
    Map<String, Object> details = new HashMap<>();
    details.put("id", saved.getId().toString());
    details.put("serviceId", saved.getName());
    details.put("displayName", saved.getDisplayName());
    details.put("ownerTeamId", saved.getOwnerTeamId().toString());
    details.put("lifecycleStatus", saved.getStatus());
    details.put("connectionStatus", saved.getConnectionStatus());
    details.put("communicationMode", saved.getCommunicationMode());
    details.put("maxConcurrentTasks", saved.getMaxConcurrentTasks());
    details.put("maxTasksPerSecond", saved.getMaxTasksPerSecond());
    if (mode == CommunicationMode.KAFKA) {
      details.put("kafkaCommandTopic", saved.getKafkaCommandTopic());
      details.put("kafkaResultTopic", saved.getKafkaResultTopic());
    }

    audit.serviceRegistered(
        actorId,
        saved.getId(),
        saved.getName(),
        saved.getDisplayName(),
        details,
        ipAddress,
        userAgent);

    // 6. Build response — connection status mới = offline
    return ServiceMapper.toResponse(saved);
  }

  // ============================================================
  // 2. UPDATE
  // ============================================================

  @Override
  public ServiceDetailResponse update(
      UUID environmentId, UUID serviceId, UpdateServiceRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");

    ServiceEntity entity = loadOrThrow(environmentId, serviceId);

    Map<String, Object> before = snapshot(entity);

    entity.update(
        request.displayName(),
        request.description(),
        request.ownerTeamId(),
        request.maxConcurrentTasks(),
        request.maxTasksPerSecond());

    ServiceEntity saved = services.save(entity);

    Map<String, Object> after = snapshot(saved);

    audit.serviceUpdated(actorId, saved.getId(), saved.getDisplayName(), before, after, null, null);

    return queryService.detail(environmentId, serviceId);
  }

  // ============================================================
  // 3. ACTIVATE
  // ============================================================

  @Override
  public ServiceDetailResponse activate(
      UUID environmentId, UUID serviceId, String reason, UUID actorId) {

    ServiceEntity entity = loadOrThrow(environmentId, serviceId);

    // Entity check: không activate service đã DELETED
    if (entity.statusEnum()
        == com.workflowplatform.core.integration.entity.enums.ServiceStatus.DELETED) {
      throw BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "SERVICE_DELETED");
    }

    entity.activate();
    ServiceEntity saved = services.save(entity);

    audit.serviceActivated(actorId, saved.getId(), saved.getDisplayName(), reason);

    return queryService.detail(environmentId, serviceId);
  }

  // ============================================================
  // 4. DEACTIVATE
  // ============================================================

  @Override
  public ServiceDetailResponse deactivate(
      UUID environmentId, UUID serviceId, String reason, UUID actorId) {

    ServiceEntity entity = loadOrThrow(environmentId, serviceId);

    entity.deactivate();
    ServiceEntity saved = services.save(entity);

    audit.serviceDeactivated(actorId, saved.getId(), saved.getDisplayName(), reason);

    return queryService.detail(environmentId, serviceId);
  }

  // ============================================================
  // 5. DELETE
  // ============================================================

  @Override
  public void delete(UUID environmentId, UUID serviceId, String reason, UUID actorId) {
    ServiceEntity entity = loadOrThrow(environmentId, serviceId);

    // Entity check: đã DELETED thì không delete lại
    if (entity.statusEnum()
        == com.workflowplatform.core.integration.entity.enums.ServiceStatus.DELETED) {
      throw BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "SERVICE_ALREADY_DELETED");
    }

    entity.delete(clock.now());
    ServiceEntity saved = services.save(entity);

    audit.serviceDeleted(actorId, saved.getId(), saved.getName(), reason);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private ServiceEntity loadOrThrow(UUID environmentId, UUID serviceId) {
    return services
        .findByIdAndEnvironmentId(serviceId, environmentId)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
  }

  private Map<String, Object> snapshot(ServiceEntity entity) {
    Map<String, Object> map = new HashMap<>();
    map.put("displayName", entity.getDisplayName());
    map.put("description", entity.getDescription());
    map.put(
        "ownerTeamId", entity.getOwnerTeamId() == null ? null : entity.getOwnerTeamId().toString());
    map.put("maxConcurrentTasks", entity.getMaxConcurrentTasks());
    map.put("maxTasksPerSecond", entity.getMaxTasksPerSecond());
    return map;
  }
}
