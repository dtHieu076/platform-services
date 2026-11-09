package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.PermissionContracts.BulkGrantTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.PermissionContracts.GroupedTopicPermissionsResponse;
import com.workflowplatform.core.integration.dto.PermissionContracts.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.dto.PermissionContracts.ReplaceServiceTopicPermissionsRequest;
import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceProcessPermissionResponse;
import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceProcessReferenceResponse;
import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceTopicPermissionResponse;
import com.workflowplatform.core.integration.entity.ServiceProcessPermissionEntity;
import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import com.workflowplatform.core.integration.integration.port.IntegrationAuditPort;
import com.workflowplatform.core.integration.integration.port.IntegrationTopicCatalogPort;
import com.workflowplatform.core.integration.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.integration.integration.port.ServiceParticipationPort;
import com.workflowplatform.core.integration.integration.port.ServiceWorkerRegistryPort;
import com.workflowplatform.core.integration.integration.port.UserLookupPort;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.repository.ServiceProcessPermissionRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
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
public class ServicePermissionService {

    private final ServiceRepository services;
    private final ServiceProcessPermissionRepository processPermissions;
    private final ServiceTopicPermissionRepository topicPermissions;
    private final UserLookupPort users;
    private final ProcessDefinitionLookupPort processDefinitions;
    private final IntegrationTopicCatalogPort topics;
    private final ServiceParticipationPort participations;
    private final ServiceWorkerRegistryPort workers;
    private final IntegrationAuditPort audit;
    private final ClockPort clock;

    // ============================================================
    // PROCESS PERMISSIONS
    // ============================================================

    @Transactional(readOnly = true)
    public List<ServiceProcessPermissionResponse> listProcessPermissions(
            UUID environmentId, UUID serviceId) {
        requireServiceExists(environmentId, serviceId);
        return enrich(processPermissions.findByServiceId(serviceId));
    }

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
            List<ServiceProcessPermissionEntity> entities = processDefinitionIds.stream()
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

    @Transactional(readOnly = true)
    public List<ServiceTopicPermissionResponse> listTopicPermissions(
            UUID environmentId, UUID serviceId) {
        requireServiceExists(environmentId, serviceId);
        return topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId).stream()
                .map(ServiceMapper::toTopicPermissionResponse)
                .toList();
    }

    public List<ServiceTopicPermissionResponse> replaceTopicPermissions(
            UUID environmentId,
            UUID serviceId,
            ReplaceServiceTopicPermissionsRequest request,
            UUID actorId) {

        requireServiceExists(environmentId, serviceId);

        Set<String> topicNames = request.topicNames();
        topicPermissions.deleteByServiceId(serviceId);
        if (!topicNames.isEmpty()) {
            Instant now = clock.now();
            List<ServiceTopicPermissionEntity> entities = topicNames.stream()
                    .map(name -> ServiceTopicPermissionEntity.grant(serviceId, UUID.randomUUID(), name, actorId, now))
                    .toList();
            topicPermissions.saveAll(entities);
        }

        audit.topicPermissionsReplaced(actorId, serviceId, topicNames, request.reason());
        return topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId).stream()
                .map(ServiceMapper::toTopicPermissionResponse)
                .toList();
    }

    public ServiceTopicPermissionResponse grantTopicPermission(
            UUID environmentId, UUID serviceId, UUID topicId, UUID actorId) {

        requireServiceExists(environmentId, serviceId);

        var topic = topics
                .findById(environmentId, topicId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.TOPIC_NOT_FOUND, "Topic not found"));

        if (!"active".equals(topic.status())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Only active topics can be granted");
        }

        boolean alreadyActive = topicPermissions
                .findByServiceIdAndTopicIdAndRevokedAtIsNull(serviceId, topicId)
                .isPresent();

        if (!alreadyActive) {
            topicPermissions.save(
                    ServiceTopicPermissionEntity.grant(serviceId, topicId, topic.name(), actorId, clock.now()));
        }

        ServiceTopicPermissionEntity result = topicPermissions
                .findByServiceIdAndTopicIdAndRevokedAtIsNull(serviceId, topicId)
                .orElseThrow();

        audit.topicPermissionGranted(
                actorId, environmentId, serviceId, result.getId(), topicId, topic.name());

        return ServiceMapper.toTopicPermissionResponse(result);
    }

    public void revokeTopicPermission(
            UUID environmentId, UUID serviceId, UUID permissionId, UUID actorId) {

        requireServiceExists(environmentId, serviceId);

        ServiceTopicPermissionEntity permission = topicPermissions
                .findByIdAndServiceIdAndRevokedAtIsNull(permissionId, serviceId)
                .orElseThrow(
                        () -> BusinessException.of(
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

    public BulkGrantTopicPermissionsResponse bulkGrantTopicPermissions(
            UUID environmentId, UUID serviceId, Set<UUID> topicIds, UUID actorId) {

        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(actorId, "actorId");

        requireServiceExists(environmentId, serviceId);
        if (topicIds == null || topicIds.isEmpty()) {
            return new BulkGrantTopicPermissionsResponse(List.of(), List.of(), List.of());
        }

        Set<UUID> alreadyGranted = new HashSet<>();
        for (ServiceTopicPermissionEntity e : topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId)) {
            alreadyGranted.add(e.getTopicId());
        }

        Instant now = clock.now();
        List<UUID> granted = new ArrayList<>();
        List<UUID> skipped = new ArrayList<>();
        List<BulkGrantTopicPermissionsResponse.FailedGrant> failed = new ArrayList<>();

        for (UUID topicId : topicIds) {
            if (topicId == null)
                continue;
            if (alreadyGranted.contains(topicId)) {
                skipped.add(topicId);
                continue;
            }

            Optional<IntegrationTopicCatalogPort.TopicSummary> topicOpt = topics.findById(environmentId, topicId);
            if (topicOpt.isEmpty()) {
                failed.add(new BulkGrantTopicPermissionsResponse.FailedGrant(topicId, "TOPIC_NOT_FOUND"));
                continue;
            }

            IntegrationTopicCatalogPort.TopicSummary topic = topicOpt.get();
            if (!"active".equalsIgnoreCase(topic.status())) {
                failed.add(new BulkGrantTopicPermissionsResponse.FailedGrant(topicId, "TOPIC_INACTIVE"));
                continue;
            }

            ServiceTopicPermissionEntity saved = topicPermissions.save(
                    ServiceTopicPermissionEntity.grant(serviceId, topicId, topic.name(), actorId, now));

            audit.topicPermissionGranted(
                    actorId, environmentId, serviceId, saved.getId(), topicId, topic.name());

            granted.add(topicId);
            alreadyGranted.add(topicId);
        }

        return new BulkGrantTopicPermissionsResponse(granted, skipped, failed);
    }

    // ============================================================
    // GROUPED VIEW
    // ============================================================

    @Transactional(readOnly = true)
    public GroupedTopicPermissionsResponse getGroupedTopicPermissions(
            UUID environmentId, UUID serviceId, String search) {

        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");

        requireServiceExists(environmentId, serviceId);

        final List<ServiceTopicPermissionEntity> permissions = topicPermissions
                .findByServiceIdAndRevokedAtIsNull(serviceId);
        if (permissions.isEmpty()) {
            return new GroupedTopicPermissionsResponse(List.of(), List.of());
        }

        final Map<UUID, ServiceTopicPermissionEntity> permissionByTopicId = new LinkedHashMap<>();
        for (ServiceTopicPermissionEntity p : permissions) {
            permissionByTopicId.putIfAbsent(p.getTopicId(), p);
        }

        final Set<String> topicNames = permissions.stream()
                .map(ServiceTopicPermissionEntity::getTopicName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, Long> workerCounts;
        try {
            workerCounts = workers.countActiveWorkersByTopic(environmentId, serviceId, topicNames);
        } catch (RuntimeException ex) {
            workerCounts = Map.of();
        }

        List<ServiceProcessReferenceResponse> allRefs;
        try {
            allRefs = participations.findAllLatestReferencesInEnvironment(environmentId);
        } catch (RuntimeException ex) {
            allRefs = List.of();
        }

        return new GroupedTopicPermissionsResponse(
                buildProcessGroups(allRefs, permissionByTopicId, workerCounts),
                buildOrphans(permissions, allRefs, workerCounts));
    }

    // ============================================================
    // INTERNAL — GROUPED HELPERS
    // ============================================================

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

        List<GroupedTopicPermissionsResponse.TopicItem> topics = byTopic.entrySet().stream()
                .map(
                        entry -> {
                            UUID topicId = entry.getKey();
                            List<ServiceProcessReferenceResponse> topicRefs = entry.getValue();
                            String topicName = topicRefs.get(0).topicName();

                            List<GroupedTopicPermissionsResponse.ServiceTaskRef> serviceTasks = topicRefs.stream()
                                    .map(r -> new GroupedTopicPermissionsResponse.ServiceTaskRef(r.elementId(),
                                            r.elementName()))
                                    .toList();

                            ServiceTopicPermissionEntity perm = permissionByTopicId.get(topicId);
                            GroupedTopicPermissionsResponse.PermissionEntry permission = perm == null ? null
                                    : toPermissionEntry(perm);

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

        Set<UUID> topicsInProcesses = allRefs.stream().map(ServiceProcessReferenceResponse::topicId)
                .collect(Collectors.toSet());

        return permissions.stream()
                .filter(p -> !topicsInProcesses.contains(p.getTopicId()))
                .map(
                        p -> new GroupedTopicPermissionsResponse.OrphanGroup(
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

    // ============================================================
    // INTERNAL — ENRICH
    // ============================================================

    private List<ServiceProcessPermissionResponse> enrich(
            List<ServiceProcessPermissionEntity> entities) {

        if (entities.isEmpty())
            return List.of();

        Set<UUID> processIds = entities.stream()
                .map(ServiceProcessPermissionEntity::getProcessDefinitionId)
                .collect(Collectors.toSet());

        Set<UUID> userIds = entities.stream()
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

    private void requireServiceExists(UUID environmentId, UUID serviceId) {
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(serviceId, "serviceId");
        services
                .findByIdAndEnvironmentId(serviceId, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
    }
}