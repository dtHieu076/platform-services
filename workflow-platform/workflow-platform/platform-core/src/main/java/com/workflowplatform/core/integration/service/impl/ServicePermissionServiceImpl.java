package com.workflowplatform.core.integration.service.impl;

import com.workflowplatform.core.integration.dto.request.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.dto.request.ReplaceServiceTopicPermissionsRequest;
import com.workflowplatform.core.integration.dto.response.BulkGrantTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.GroupedTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceProcessPermissionResponse;
import com.workflowplatform.core.integration.dto.response.ServiceProcessReferenceResponse;
import com.workflowplatform.core.integration.dto.response.ServiceTopicPermissionResponse;
import com.workflowplatform.core.integration.entity.ServiceProcessPermissionEntity;
import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import com.workflowplatform.core.integration.integration.IntegrationAuditPort;
import com.workflowplatform.core.integration.integration.IntegrationTopicCatalogPort;
import com.workflowplatform.core.integration.integration.ProcessDefinitionLookupPort;
import com.workflowplatform.core.integration.integration.ServiceProcessParticipationPort;
import com.workflowplatform.core.integration.integration.ServiceTopicWorkerCountPort;
import com.workflowplatform.core.integration.integration.UserLookupPort;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.repository.ServiceProcessPermissionRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.service.ServicePermissionService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ServicePermissionServiceImpl implements ServicePermissionService {

  private final ServiceRepository services;
  private final ServiceProcessPermissionRepository processPermissions;
  private final ServiceTopicPermissionRepository topicPermissions;

  private final IntegrationTopicCatalogPort topics;
  private final IntegrationAuditPort audit;
  private final ClockPort clock;
  private final ServiceProcessParticipationPort participations;
  private final ServiceTopicWorkerCountPort topicWorkers;
  private final ProcessDefinitionLookupPort processDefinitions;
  private final UserLookupPort users;

  // ============================================================
  // PROCESS PERMISSIONS
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<ServiceProcessPermissionResponse> listProcessPermissions(
      UUID environmentId, UUID serviceId) {

    requireServiceExists(environmentId, serviceId);

    var entities = processPermissions.findByServiceId(serviceId);
    return enrich(entities);
  }

  @Override
  public List<ServiceProcessPermissionResponse> replaceProcessPermissions(
      UUID environmentId,
      UUID serviceId,
      ReplaceServiceProcessPermissionsRequest request,
      UUID actorId) {

    requireServiceExists(environmentId, serviceId);
    Set<UUID> processDefinitionIds = request.processDefinitionIds();

    processPermissions.deleteByServiceId(serviceId);
    if (!processDefinitionIds.isEmpty()) {
      Instant now = clock.now();
      List<ServiceProcessPermissionEntity> entities =
          processDefinitionIds.stream()
              .map(id -> ServiceProcessPermissionEntity.grant(serviceId, id, actorId, now))
              .toList();
      processPermissions.saveAll(entities);
    }

    audit.processPermissionsReplaced(actorId, serviceId, processDefinitionIds, request.reason());
    return enrich(processPermissions.findByServiceId(serviceId));
  }

  // ============================================================
  // TOPIC PERMISSIONS
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<ServiceTopicPermissionResponse> listTopicPermissions(
      UUID environmentId, UUID serviceId) {

    requireServiceExists(environmentId, serviceId);
    return topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId).stream()
        .map(ServiceMapper::toTopicPermissionResponse)
        .toList();
  }

  @Override
  public List<ServiceTopicPermissionResponse> replaceTopicPermissions(
      UUID environmentId,
      UUID serviceId,
      ReplaceServiceTopicPermissionsRequest request,
      UUID actorId) {

    requireServiceExists(environmentId, serviceId);

    Set<String> topicNames = request.topicNames();

    // Replace = delete all + insert new (giống code cũ)
    topicPermissions.deleteByServiceId(serviceId);
    if (!topicNames.isEmpty()) {
      Instant now = clock.now();
      List<ServiceTopicPermissionEntity> entities =
          topicNames.stream()
              .map(
                  name ->
                      ServiceTopicPermissionEntity.grant(
                          serviceId, UUID.randomUUID(), name, actorId, now))
              .toList();
      topicPermissions.saveAll(entities);
    }

    audit.topicPermissionsReplaced(actorId, serviceId, topicNames, request.reason());

    return topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId).stream()
        .map(ServiceMapper::toTopicPermissionResponse)
        .toList();
  }

  // ============================================================
  // GRANT / REVOKE
  // ============================================================

  @Override
  public ServiceTopicPermissionResponse grantTopicPermission(
      UUID environmentId, UUID serviceId, UUID topicId, UUID actorId) {

    requireServiceExists(environmentId, serviceId);

    // Topic phải tồn tại và active
    var topic =
        topics
            .findById(environmentId, topicId)
            .orElseThrow(() -> BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "Topic not found"));

    if (!"active".equals(topic.status())) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Only active topics can be granted");
    }

    // Nếu đã có permission active → không tạo duplicate
    boolean alreadyActive =
        topicPermissions
            .findByServiceIdAndTopicIdAndRevokedAtIsNull(serviceId, topicId)
            .isPresent();

    if (!alreadyActive) {
      ServiceTopicPermissionEntity entity =
          ServiceTopicPermissionEntity.grant(
              serviceId, topicId, topic.name(), actorId, clock.now());
      topicPermissions.save(entity);
    }

    // Trả về permission active hiện tại
    ServiceTopicPermissionEntity result =
        topicPermissions
            .findByServiceIdAndTopicIdAndRevokedAtIsNull(serviceId, topicId)
            .orElseThrow();

    audit.topicPermissionGranted(
        actorId, environmentId, serviceId, result.getId(), topicId, topic.name());

    return ServiceMapper.toTopicPermissionResponse(result);
  }

  @Override
  public void revokeTopicPermission(
      UUID environmentId, UUID serviceId, UUID permissionId, UUID actorId) {

    requireServiceExists(environmentId, serviceId);

    ServiceTopicPermissionEntity permission =
        topicPermissions
            .findByIdAndServiceIdAndRevokedAtIsNull(permissionId, serviceId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.SERVICE_TOPIC_PERMISSION_NOT_FOUND,
                        "Active topic permission not found"));

    permission.revoke(actorId, clock.now());
    topicPermissions.save(permission);

    audit.topicPermissionRevoked(
        actorId,
        environmentId,
        serviceId,
        permission.getId(),
        permission.getTopicId(),
        permission.getTopicName());
  }

  // ============================================================
  // BULK GRANT
  // ============================================================

  @Override
  public BulkGrantTopicPermissionsResponse bulkGrantTopicPermissions(
      UUID environmentId, UUID serviceId, Set<UUID> topicIds, UUID actorId) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(actorId, "actorId");

    requireServiceExists(environmentId, serviceId);

    if (topicIds == null || topicIds.isEmpty()) {
      return new BulkGrantTopicPermissionsResponse(List.of(), List.of(), List.of());
    }

    // Load existing active permissions một lần để tránh N query check trùng.
    Set<UUID> alreadyGranted = new HashSet<>();
    for (ServiceTopicPermissionEntity e :
        topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId)) {
      alreadyGranted.add(e.getTopicId());
    }

    Instant now = clock.now();

    List<UUID> granted = new ArrayList<>();
    List<UUID> skipped = new ArrayList<>();
    List<BulkGrantTopicPermissionsResponse.FailedGrant> failed = new ArrayList<>();

    for (UUID topicId : topicIds) {
      if (topicId == null) {
        continue;
      }

      if (alreadyGranted.contains(topicId)) {
        skipped.add(topicId);
        continue;
      }

      Optional<IntegrationTopicCatalogPort.TopicSummary> topicOpt =
          topics.findById(environmentId, topicId);

      if (topicOpt.isEmpty()) {
        failed.add(new BulkGrantTopicPermissionsResponse.FailedGrant(topicId, "TOPIC_NOT_FOUND"));
        continue;
      }

      IntegrationTopicCatalogPort.TopicSummary topic = topicOpt.get();

      if (!"active".equalsIgnoreCase(topic.status())) {
        failed.add(new BulkGrantTopicPermissionsResponse.FailedGrant(topicId, "TOPIC_INACTIVE"));
        continue;
      }

      ServiceTopicPermissionEntity entity =
          ServiceTopicPermissionEntity.grant(serviceId, topicId, topic.name(), actorId, now);
      ServiceTopicPermissionEntity saved = topicPermissions.save(entity);

      audit.topicPermissionGranted(
          actorId, environmentId, serviceId, saved.getId(), topicId, topic.name());

      granted.add(topicId);
      alreadyGranted.add(topicId); // guard cho input có trùng
    }

    return new BulkGrantTopicPermissionsResponse(granted, skipped, failed);
  }

  // ============================================================
  // GROUPED VIEW
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  @SuppressWarnings("null")
  public GroupedTopicPermissionsResponse getGroupedTopicPermissions(
      UUID environmentId, UUID serviceId, String search) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");

    requireServiceExists(environmentId, serviceId);

    // 1. Load active permissions (đã filter theo search nếu có)
    final List<ServiceTopicPermissionEntity> permissions =
        topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId);

    if (permissions.isEmpty()) {
      return new GroupedTopicPermissionsResponse(List.of(), List.of());
    }

    // 2. Index permission theo topicId
    final Map<UUID, ServiceTopicPermissionEntity> permissionByTopicId =
        indexPermissionsByTopicId(permissions);

    // 3. Worker count per topicName
    final Set<String> topicNames =
        permissions.stream()
            .map(ServiceTopicPermissionEntity::getTopicName)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    final Map<String, Long> workerCounts =
        safeLoadTopicWorkerCounts(environmentId, serviceId, topicNames);

    // 4. Load TẤT CẢ reference của mọi process active trong environment
    final List<ServiceProcessReferenceResponse> allRefs =
        safeLoadAllReferencesInEnvironment(environmentId);

    // 6. Group references by processDefinitionId
    final List<GroupedTopicPermissionsResponse.ProcessGroup> processGroups =
        buildProcessGroups(allRefs, permissionByTopicId, workerCounts);

    // 7. Orphans: granted topic không xuất hiện trong bất kỳ process nào
    final List<GroupedTopicPermissionsResponse.OrphanGroup> orphans =
        buildOrphans(permissions, allRefs, workerCounts);

    return new GroupedTopicPermissionsResponse(processGroups, orphans);
  }

  // ============================================================
  // PRIVATE — GROUPED HELPERS
  // ============================================================

  private Map<UUID, ServiceTopicPermissionEntity> indexPermissionsByTopicId(
      List<ServiceTopicPermissionEntity> permissions) {

    Map<UUID, ServiceTopicPermissionEntity> map = new LinkedHashMap<>();
    for (ServiceTopicPermissionEntity p : permissions) {
      map.putIfAbsent(p.getTopicId(), p);
    }
    return map;
  }

  private Map<String, Long> safeLoadTopicWorkerCounts(
      UUID environmentId, UUID serviceId, Set<String> topicNames) {
    try {
      return topicWorkers.countActiveWorkersByTopic(environmentId, serviceId, topicNames);
    } catch (RuntimeException ex) {
      return Map.of();
    }
  }

  @SuppressWarnings("null")
  private List<GroupedTopicPermissionsResponse.ProcessGroup> buildProcessGroups(
      List<ServiceProcessReferenceResponse> allRefs,
      Map<UUID, ServiceTopicPermissionEntity> permissionByTopicId,
      Map<String, Long> workerCounts) {

    Map<UUID, List<ServiceProcessReferenceResponse>> byProcess = new LinkedHashMap<>();
    for (ServiceProcessReferenceResponse ref : allRefs) {
      byProcess.computeIfAbsent(ref.processDefinitionId(), k -> new ArrayList<>()).add(ref);
    }

    return byProcess.values().stream()
        .map(refs -> buildProcessGroup(refs, permissionByTopicId, workerCounts))
        .toList();
  }

  @SuppressWarnings("null")
  private GroupedTopicPermissionsResponse.ProcessGroup buildProcessGroup(
      List<ServiceProcessReferenceResponse> refs,
      Map<UUID, ServiceTopicPermissionEntity> permissionByTopicId,
      Map<String, Long> workerCounts) {

    ServiceProcessReferenceResponse head = refs.get(0);

    Map<UUID, List<ServiceProcessReferenceResponse>> byTopic = new LinkedHashMap<>();
    for (ServiceProcessReferenceResponse ref : refs) {
      byTopic.computeIfAbsent(ref.topicId(), k -> new ArrayList<>()).add(ref);
    }

    List<GroupedTopicPermissionsResponse.TopicItem> topics =
        byTopic.entrySet().stream()
            .map(
                entry -> {
                  UUID topicId = entry.getKey();
                  List<ServiceProcessReferenceResponse> topicRefs = entry.getValue();
                  String topicName = topicRefs.get(0).topicName();

                  List<GroupedTopicPermissionsResponse.ServiceTaskRef> serviceTasks =
                      topicRefs.stream()
                          .map(
                              r ->
                                  new GroupedTopicPermissionsResponse.ServiceTaskRef(
                                      r.elementId(), r.elementName()))
                          .toList();

                  ServiceTopicPermissionEntity perm = permissionByTopicId.get(topicId);
                  GroupedTopicPermissionsResponse.PermissionEntry permission =
                      perm == null ? null : toPermissionEntry(perm);

                  return new GroupedTopicPermissionsResponse.TopicItem(
                      topicId, topicName, serviceTasks, permission, workerCounts.get(topicName));
                })
            .toList();

    int grantedCount = (int) topics.stream().filter(t -> t.permission() != null).count();

    return new GroupedTopicPermissionsResponse.ProcessGroup(
        head.processDefinitionId(),
        head.processKey(),
        head.processName(),
        head.processStatus(),
        head.ownerTeamId(),
        head.ownerTeamName(),
        head.latestVersion(),
        topics.size(),
        grantedCount,
        topics);
  }

  @SuppressWarnings("null")
  private List<GroupedTopicPermissionsResponse.OrphanGroup> buildOrphans(
      List<ServiceTopicPermissionEntity> permissions,
      List<ServiceProcessReferenceResponse> allRefs,
      Map<String, Long> workerCounts) {

    Set<UUID> topicsInProcesses =
        allRefs.stream().map(ServiceProcessReferenceResponse::topicId).collect(Collectors.toSet());

    return permissions.stream()
        .filter(p -> !topicsInProcesses.contains(p.getTopicId()))
        .map(
            p ->
                new GroupedTopicPermissionsResponse.OrphanGroup(
                    p.getTopicId(),
                    p.getTopicName(),
                    toPermissionEntry(p),
                    workerCounts.get(p.getTopicName())))
        .toList();
  }

  private GroupedTopicPermissionsResponse.PermissionEntry toPermissionEntry(
      ServiceTopicPermissionEntity entity) {
    return new GroupedTopicPermissionsResponse.PermissionEntry(
        entity.getId(),
        entity.getGrantedAt(),
        entity.getGrantedBy(),
        entity.getRevokedAt(),
        entity.getRevokedBy());
  }

  private List<ServiceProcessReferenceResponse> safeLoadAllReferencesInEnvironment(
      UUID environmentId) {
    try {
      return participations.findAllLatestReferencesInEnvironment(environmentId);
    } catch (RuntimeException ex) {
      return List.of();
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private void requireServiceExists(UUID environmentId, UUID serviceId) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    services
        .findByIdAndEnvironmentId(serviceId, environmentId)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
  }

  private List<ServiceProcessPermissionResponse> enrich(
      List<ServiceProcessPermissionEntity> entities) {

    if (entities.isEmpty()) return List.of();

    Set<UUID> processIds =
        entities.stream()
            .map(ServiceProcessPermissionEntity::getProcessDefinitionId)
            .collect(Collectors.toSet());

    Set<UUID> userIds =
        entities.stream()
            .map(ServiceProcessPermissionEntity::getGrantedBy)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    var defs = processDefinitions.findAllByIds(processIds);
    var actors = users.findAllByIds(userIds);

    return entities.stream()
        .map(
            e -> {
              var def = defs.get(e.getProcessDefinitionId());
              var actor = e.getGrantedBy() == null ? null : actors.get(e.getGrantedBy());

              return ServiceMapper.toProcessPermissionResponse(
                  e,
                  def == null ? null : def.name(),
                  def == null ? null : def.bpmnProcessId(),
                  def == null ? null : def.latestVersion(),
                  def == null ? null : def.status(),
                  actor == null ? null : actor.displayName());
            })
        .toList();
  }
}
