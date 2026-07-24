package com.workflowplatform.core.processdefinition;

import com.workflowplatform.core.backgroundjob.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.BackgroundJobRepository;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.infrastructure.redis.cache.CacheService;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.workflowplatform.core.integration.ServiceEntity;
import com.workflowplatform.core.integration.ServiceRepository;
import com.workflowplatform.core.integration.ServiceTopicPermissionRepository;
import com.workflowplatform.core.processdefinition.dto.*;
import com.workflowplatform.core.processinstance.ProcessInstanceElementRepository;
import com.workflowplatform.core.topic.TopicEntity;
import com.workflowplatform.core.topic.TopicRepository;
import com.workflowplatform.core.user.TeamEntity;
import com.workflowplatform.core.user.TeamRepository;
import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessDefinitionServiceImpl implements ProcessDefinitionService {

    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ProcessDefinitionVersionRepository versionRepository;
    private final ProcessTagRepository tagRepository;
    private final TagMasterRepository tagMasterRepository;
    private final ProcessInstanceElementRepository elementRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final BackgroundJobRepository backgroundJobRepository;
    private final TopicRepository topicRepository;
    private final ServiceTopicPermissionRepository serviceTopicPermissionRepository;
    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final EntityManager entityManager;
    private final CacheService cacheService;

    @Override
    @Transactional
    public ProcessDefinitionResponse deploy(String environment, MultipartFile file,
            DeployProcessDefinitionRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        validateBpmnFileExtension(file);
        if (request == null || request.getOwnerTeamId() == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Owner team ID is required");
        }
        byte[] fileBytes = readAllBytes(file);
        Document document = parseXml(fileBytes);
        String bpmnProcessId = extractBpmnProcessId(document);
        List<String> jobTypes = extractServiceTaskJobTypes(document);

        // Kiểm tra độc quyền quy trình xuyên team
        Optional<ProcessDefinitionEntity> existing = processDefinitionRepository
                .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, bpmnProcessId);
        if (existing.isPresent() && !existing.get().getOwnerTeamId().equals(request.getOwnerTeamId())) {
            throw BusinessException.of(ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
                    "bpmn_process_id already belongs to a different team");
        }
        teamRepository.findById(request.getOwnerTeamId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.TEAM_NOT_FOUND));

        DeployResult deployResult = zeebeCommandService.deployResource(fileBytes, file.getOriginalFilename());

        ProcessDefinitionEntity processDefinition = existing.orElseGet(ProcessDefinitionEntity::new);
        boolean isNewProcess = existing.isEmpty();
        if (isNewProcess) {
            processDefinition.setEnvironmentId(environmentId);
            processDefinition.setBpmnProcessId(bpmnProcessId);
            processDefinition.setStatus("active");
            processDefinition.setLatestVersion(1);
            processDefinition.setCreatedBy(currentUser().getId());
        } else {
            processDefinition.setLatestVersion(processDefinition.getLatestVersion() + 1);
        }
        processDefinition.setName(request.getName());
        processDefinition.setDescription(request.getDescription());
        processDefinition.setOwnerTeamId(request.getOwnerTeamId());
        processDefinition = processDefinitionRepository.save(processDefinition);

        long deployedKey = deployResult.processes().stream()
                .filter(p -> p.bpmnProcessId().equals(bpmnProcessId))
                .mapToLong(p -> p.processDefinitionKey())
                .findFirst().orElse(0L);

        // XML Canonicalization & bhash
        byte[] canonicalXml = canonicalizeXml(fileBytes);
        String bpmnHash = sha256(canonicalXml);

        boolean zeebeVersionSame = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(processDefinition.getId(),
                        processDefinition.getLatestVersion() - 1)
                .map(v -> v.getZeebeProcessDefinitionKey().equals(deployedKey))
                .orElse(false);

        String changeSummary = request.getChangeSummary();
        if (zeebeVersionSame) {
            changeSummary = (changeSummary == null ? "" : changeSummary + " ") + "[zeebe_version_same=true]";
        }

        ProcessDefinitionVersionEntity version = new ProcessDefinitionVersionEntity();
        version.setProcessDefinitionId(processDefinition.getId());
        version.setVersionNumber(processDefinition.getLatestVersion());
        version.setZeebeDeploymentKey(deployResult.deploymentKey());
        version.setZeebeProcessDefinitionKey(deployedKey);
        version.setBpmnContent(new String(fileBytes, java.nio.charset.StandardCharsets.UTF_8));
        version.setBpmnHash(bpmnHash);
        version.setDeploySource(request.getDeploySource() != null ? request.getDeploySource() : "manual");
        version.setMigrationPolicy(request.getMigrationPolicy() == null ? "keep_old" : request.getMigrationPolicy());
        version.setDeployedBy(currentUser().getId());
        version.setDeployedAt(Instant.now());
        version.setChangeSummary(changeSummary);
        versionRepository.save(version);

        // Đồng bộ hóa nhãn thông qua tags_master
        syncProcessTags(processDefinition.getId(), request.getTags());

        // Đăng ký Topics tự động
        for (String jobType : jobTypes) {
            entityManager.createNativeQuery(
                    "INSERT INTO topics (id, environment_id, name, created_at, updated_at) " +
                            "VALUES (gen_random_uuid(), :envId, :name, now(), now()) " +
                            "ON CONFLICT (environment_id, name) DO NOTHING")
                    .setParameter("envId", environmentId)
                    .setParameter("name", jobType)
                    .executeUpdate();
        }

        // Tạo tác vụ di trú chạy nền tự động nếu cấu hình migrate
        if ("migrate".equals(request.getMigrationPolicy()) && !isNewProcess) {
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("instance_migrate");
            job.setStatus("queued");
            job.setPayload(Map.of(
                    "processDefinitionId", processDefinition.getId().toString(),
                    "targetVersion", processDefinition.getLatestVersion()));
            job.setCreatedBy(currentUser().getId());
            job.setCreatedAt(Instant.now());
            backgroundJobRepository.save(job);
        }

        auditLogWriter.write(environmentId, "process.deploy", "process_definition",
                processDefinition.getId().toString(),
                processDefinition.getName(), null, Map.of("version", version.getVersionNumber()), null);

        return toResponse(processDefinition, version);
    }

    @Override
    public PageResponse<ProcessDefinitionListItemResponse> list(String environment, Integer page, Integer pageSize,
            String status, UUID teamId, String search, List<String> tags, String sortBy, String sortDir) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = currentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        Specification<ProcessDefinitionEntity> spec = (root, query, cb) -> cb.equal(root.get("environmentId"),
                environmentId);
        if (scopeTeamIds != null) {
            spec = spec.and((root, query, cb) -> root.get("ownerTeamId").in(scopeTeamIds));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (teamId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ownerTeamId"), teamId));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("bpmnProcessId")), pattern)));
        }

        String sortField = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy;
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Page<ProcessDefinitionEntity> pageResult = processDefinitionRepository.findAll(spec,
                PageRequest.of(page - 1, pageSize, Sort.by(direction, sortField)));

        return PageResponse.fromPage(pageResult, entity -> {
            TeamEntity team = teamRepository.findById(entity.getOwnerTeamId()).orElse(null);

            // Đếm số instances chạy và incident shadow
            long runningCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM process_instances WHERE process_definition_id = :id AND status = 'running'")
                    .setParameter("id", entity.getId()).getSingleResult()).longValue();
            long incidentCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM incidents WHERE process_instance_id IN (SELECT id FROM process_instances WHERE process_definition_id = :id) AND status = 'open'")
                    .setParameter("id", entity.getId()).getSingleResult()).longValue();

            ProcessDefinitionListItemResponse dto = new ProcessDefinitionListItemResponse();
            dto.setId(entity.getId());
            dto.setBpmnProcessId(entity.getBpmnProcessId());
            dto.setName(entity.getName());
            dto.setDescription(entity.getDescription());
            dto.setStatus(entity.getStatus());
            dto.setLatestVersion(entity.getLatestVersion());
            dto.setOwnerTeamId(entity.getOwnerTeamId());
            dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
            dto.setTags(tagRepository.findTagNamesByProcessDefinitionId(entity.getId()));
            dto.setRunningInstanceCount((int) runningCount);
            dto.setOpenIncidentCount((int) incidentCount);
            dto.setCreatedAt(entity.getCreatedAt());
            dto.setUpdatedAt(entity.getUpdatedAt());
            return dto;
        });
    }

    @Override
    public ProcessDefinitionDetailResponse getById(String environment, UUID id, Boolean includeBpmn,
            Boolean includeVersions) {
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        List<?> statusCounts = entityManager.createNativeQuery(
                "SELECT status, COUNT(*) FROM process_instances WHERE process_definition_id = :id GROUP BY status")
                .setParameter("id", id).getResultList();
        Map<String, Integer> instanceStats = new HashMap<>();
        for (String s : List.of("running", "suspended", "completed", "terminated", "incident")) {
            instanceStats.put(s, 0);
        }
        for (Object row : statusCounts) {
            Object[] r = (Object[]) row;
            instanceStats.put((String) r[0], ((Number) r[1]).intValue());
        }

        List<ProcessDefinitionVersionResponse> versions = new ArrayList<>();
        if (Boolean.TRUE.equals(includeVersions)) {
            List<ProcessDefinitionVersionEntity> versionEntities = versionRepository
                    .findByProcessDefinitionIdOrderByVersionNumberDesc(id);
            for (ProcessDefinitionVersionEntity v : versionEntities) {
                UserEntity deployer = v.getDeployedBy() == null ? null
                        : userRepository.findById(v.getDeployedBy()).orElse(null);
                ProcessDefinitionVersionResponse vr = new ProcessDefinitionVersionResponse();
                vr.setVersionNumber(v.getVersionNumber());
                vr.setZeebeDeploymentKey(v.getZeebeDeploymentKey());
                vr.setZeebeProcessDefinitionKey(v.getZeebeProcessDefinitionKey());
                vr.setDeploySource(v.getDeploySource());
                vr.setDeployedBy(v.getDeployedBy());
                vr.setDeployedByName(deployer == null ? null : deployer.getDisplayName());
                vr.setDeployedAt(v.getDeployedAt());
                vr.setChangeSummary(v.getChangeSummary());
                vr.setBpmnContent(Boolean.TRUE.equals(includeBpmn) ? v.getBpmnContent() : null);
                versions.add(vr);
            }
        }

        TeamEntity team = teamRepository.findById(entity.getOwnerTeamId()).orElse(null);
        ProcessDefinitionDetailResponse dto = new ProcessDefinitionDetailResponse();
        dto.setId(entity.getId());
        dto.setBpmnProcessId(entity.getBpmnProcessId());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setStatus(entity.getStatus());
        dto.setLatestVersion(entity.getLatestVersion());
        dto.setOwnerTeamId(entity.getOwnerTeamId());
        dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
        dto.setTags(tagRepository.findTagNamesByProcessDefinitionId(id));
        dto.setInstanceStats(instanceStats);
        dto.setVersions(versions);
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    @Override
    public ProcessDefinitionVersionResponse getVersion(String environment, UUID id, Integer versionNumber) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        ProcessDefinitionVersionEntity version = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, versionNumber)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

        UserEntity deployer = version.getDeployedBy() == null ? null
                : userRepository.findById(version.getDeployedBy()).orElse(null);

        ProcessDefinitionVersionResponse dto = new ProcessDefinitionVersionResponse();
        dto.setVersionNumber(version.getVersionNumber());
        dto.setZeebeDeploymentKey(version.getZeebeDeploymentKey());
        dto.setZeebeProcessDefinitionKey(version.getZeebeProcessDefinitionKey());
        dto.setDeploySource(version.getDeploySource());
        dto.setDeployedBy(version.getDeployedBy());
        dto.setDeployedByName(deployer == null ? null : deployer.getDisplayName());
        dto.setDeployedAt(version.getDeployedAt());
        dto.setChangeSummary(version.getChangeSummary());
        dto.setBpmnContent(version.getBpmnContent());
        return dto;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse suspend(String environment, UUID id, SuspendProcessDefinitionRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        entity.setStatus("suspended");
        processDefinitionRepository.save(entity);

        int suspendedCount = 0;
        if (request != null && Boolean.TRUE.equals(request.getSuspendRunningInstances())) {
            suspendedCount = entityManager.createNativeQuery(
                    "UPDATE process_instances SET status='suspended' WHERE process_definition_id = :id AND status = 'running'")
                    .setParameter("id", id).executeUpdate();
        }

        auditLogWriter.write(environmentId, "process.suspend", "process_definition", id.toString(), entity.getName(),
                Map.of("status", "active"), Map.of("status", "suspended", "suspendedInstancesCount", suspendedCount),
                request != null ? request.getReason() : null);

        ProcessDefinitionResponse response = toBasicResponse(entity);
        response.setSuspendedInstanceCount(suspendedCount);
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse activate(String environment, UUID id) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        entity.setStatus("active");
        processDefinitionRepository.save(entity);

        auditLogWriter.write(environmentId, "process.activate", "process_definition", id.toString(), entity.getName(),
                Map.of("status", "suspended"), Map.of("status", "active"), null);

        return toBasicResponse(entity);
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse archive(String environment, UUID id, ArchiveProcessDefinitionRequest request) {
        // 1. Resolve environment and fetch process definition entity
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        // 2. Validate user scope/permission
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        // 3. BR-004: Validate mandatory archive reason (minimum 10 characters)
        if (request.getReason() == null || request.getReason().trim().length() < 10) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Lý do lưu trữ quy trình phải đạt tối thiểu 10 ký tự");
        }

        // 4. Count active running instances
        long runningCount = ((Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM process_instances WHERE process_definition_id = :id AND status = 'running'")
                .setParameter("id", id).getSingleResult()).longValue();

        // 5. BR-003: Check running instances block if force override is not enabled
        if (runningCount > 0 && !Boolean.TRUE.equals(request.getForce())) {
            throw BusinessException.of(ErrorCode.INSTANCE_STILL_RUNNING,
                    "Không thể lưu trữ khi còn " + runningCount + " instance đang chạy");
        }

        // 6. Update entity status and metadata to archived
        entity.setStatus("archived");
        entity.setArchivedAt(Instant.now());
        entity.setArchivedBy(currentUser().getId());
        entity.setArchivedReason(request.getReason());
        processDefinitionRepository.save(entity);

        // 7. Force archive: Terminate all active running instances if requested
        if (runningCount > 0 && Boolean.TRUE.equals(request.getForce())) {
            entityManager.createNativeQuery(
                    "UPDATE process_instances SET status='terminated', end_time=now(), terminate_reason=:reason WHERE process_definition_id = :id AND status = 'running'")
                    .setParameter("id", id)
                    .setParameter("reason", "Canceled due to process definition archive force override")
                    .executeUpdate();
        }

        // 8. Write system audit log
        auditLogWriter.write(environmentId, "process.archive", "process_definition", id.toString(), entity.getName(),
                null, Map.of("status", "archived", "instancesTerminatedCount", runningCount), request.getReason());

        // 9. Return the updated process definition response
        return toBasicResponse(entity);
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse unarchive(String environment, UUID id, UnarchiveProcessDefinitionRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);

        CurrentUser currentUser = currentUser();
        if (!currentUser.isPlatformAdmin()) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin mới có quyền khôi phục quy trình");
        }

        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        if (!"archived".equals(entity.getStatus())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Quy trình không ở trạng thái lưu trữ");
        }

        if (!entity.getBpmnProcessId().equals(request.getBpmnProcessId())) {
            throw BusinessException.of(ErrorCode.CONFIRMATION_REQUIRED, "Mã bpmn_process_id nhập vào không khớp");
        }

        // Kiểm tra thời gian ân hạn 30 ngày
        long daysInGrace = Duration.between(entity.getArchivedAt(), Instant.now()).toDays();
        if (daysInGrace > 30) {
            throw BusinessException.of(ErrorCode.UNARCHIVE_GRACE_PERIOD_EXCEEDED,
                    "Đã vượt quá thời hạn khôi phục 30 ngày");
        }

        entity.setStatus("active");
        entity.setArchivedAt(null);
        entity.setArchivedBy(null);
        entity.setArchivedReason(null);
        processDefinitionRepository.save(entity);

        auditLogWriter.write(environmentId, "process.unarchive", "process_definition", id.toString(), entity.getName(),
                Map.of("status", "archived"), Map.of("status", "active"), request.getReason());

        return toBasicResponse(entity);
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse changeOwner(String environment, UUID id, ChangeOwnerRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        TeamEntity targetTeam = teamRepository.findById(request.getOwnerTeamId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.TEAM_NOT_FOUND));

        UUID oldOwnerTeamId = entity.getOwnerTeamId();
        entity.setOwnerTeamId(request.getOwnerTeamId());
        processDefinitionRepository.save(entity);

        auditLogWriter.write(environmentId, "process.owner_change", "process_definition", id.toString(),
                entity.getName(),
                Map.of("owner_team_id", oldOwnerTeamId), Map.of("owner_team_id", request.getOwnerTeamId()), null);

        ProcessDefinitionResponse response = toBasicResponse(entity);
        response.setOwnerTeamName(targetTeam.getDisplayName());
        return response;
    }

    @Override
    public VersionDiffResponse diffVersions(String environment, UUID id, Integer fromVersion, Integer toVersion) {
        ProcessDefinitionVersionEntity fromEntity = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, fromVersion)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));
        ProcessDefinitionVersionEntity toEntity = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, toVersion)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

        Map<String, String[]> elementsFrom = extractElementMap(parseXml(fromEntity.getBpmnContent().getBytes()));
        Map<String, String[]> elementsTo = extractElementMap(parseXml(toEntity.getBpmnContent().getBytes()));

        List<VersionDiffResponse.ElementInfo> added = new ArrayList<>();
        List<VersionDiffResponse.ElementInfo> removed = new ArrayList<>();
        List<VersionDiffResponse.ModifiedElement> modified = new ArrayList<>();

        for (String elementId : elementsTo.keySet()) {
            if (!elementsFrom.containsKey(elementId)) {
                added.add(new VersionDiffResponse.ElementInfo(elementId, elementsTo.get(elementId)[0],
                        elementsTo.get(elementId)[1]));
            }
        }
        for (String elementId : elementsFrom.keySet()) {
            if (!elementsTo.containsKey(elementId)) {
                removed.add(new VersionDiffResponse.ElementInfo(elementId, elementsFrom.get(elementId)[0],
                        elementsFrom.get(elementId)[1]));
            }
        }
        for (String elementId : elementsFrom.keySet()) {
            if (elementsTo.containsKey(elementId)) {
                String[] before = elementsFrom.get(elementId);
                String[] after = elementsTo.get(elementId);
                if (!Objects.equals(before[0], after[0])) {
                    modified.add(new VersionDiffResponse.ModifiedElement(elementId, "name", before[0], after[0]));
                }
                if (!Objects.equals(before[1], after[1])) {
                    modified.add(new VersionDiffResponse.ModifiedElement(elementId, "type", before[1], after[1]));
                }
            }
        }

        VersionDiffResponse response = new VersionDiffResponse();
        response.setFromVersion(fromVersion);
        response.setToVersion(toVersion);
        response.setAddedElements(added);
        response.setRemovedElements(removed);
        response.setModifiedElements(modified);
        response.setSequenceFlowChanges(List.of());
        return response;
    }

    @Override
    @Transactional
    public BackgroundJobResponse migrate(String environment, UUID id, MigrateProcessDefinitionRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        MigratePreflightRequest preflightReq = new MigratePreflightRequest(request.getTargetVersion(),
                request.getElementMapping());
        MigratePreflightResponse preflightRes = migratePreflight(environment, id, null, preflightReq);
        if (!preflightRes.isCompatible()) {
            throw BusinessException.of(ErrorCode.MIGRATION_MAPPING_INCOMPLETE,
                    "Cấu trúc không tương thích, thiếu ánh xạ phần tử: " + preflightRes.getUnmappedElements());
        }

        long estimatedCount = ((Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM process_instances WHERE process_definition_id = :id AND status = 'running'")
                .setParameter("id", id).getSingleResult()).longValue();

        BackgroundJobEntity job = new BackgroundJobEntity();
        job.setJobType("instance_migrate");
        job.setStatus("queued");
        job.setPayload(Map.of(
                "processDefinitionId", id.toString(),
                "targetVersion", request.getTargetVersion(),
                "elementMapping", request.getElementMapping() != null ? request.getElementMapping() : List.of()));
        job.setCreatedBy(currentUser().getId());
        job.setCreatedAt(Instant.now());
        job = backgroundJobRepository.save(job);

        auditLogWriter.write(environmentId, "process.migrate", "process_definition", id.toString(), entity.getName(),
                null, Map.of("jobId", job.getId(), "estimatedCount", estimatedCount), null);

        return BackgroundJobResponse.builder()
                .id(job.getId())
                .jobType("instance_migrate")
                .status("queued")
                .createdAt(job.getCreatedAt())
                .build();
    }

    @Override
    public MigratePreflightResponse migratePreflight(String environment, UUID id, MultipartFile bpmnFile,
            MigratePreflightRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        byte[] targetXmlBytes;
        if (bpmnFile != null) {
            targetXmlBytes = readAllBytes(bpmnFile);
        } else {
            ProcessDefinitionVersionEntity version = versionRepository
                    .findByProcessDefinitionIdAndVersionNumber(id, request.getTargetVersion())
                    .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));
            targetXmlBytes = version.getBpmnContent().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }

        Map<String, String[]> targetElements = extractElementMap(parseXml(targetXmlBytes));

        List<String> activeElementIds = elementRepository.findByProcessInstanceIdAndState(id, "active").stream()
                .map(com.workflowplatform.core.processinstance.ProcessInstanceElementEntity::getElementId)
                .distinct().toList();

        Map<String, String> currentMapping = new HashMap<>();
        if (request.getElementMapping() != null) {
            request.getElementMapping().forEach(m -> currentMapping.put(m.getFromElementId(), m.getToElementId()));
        }

        List<String> unmapped = new ArrayList<>();
        for (String activeId : activeElementIds) {
            if (targetElements.containsKey(activeId)) {
                continue;
            }
            if (currentMapping.containsKey(activeId) && targetElements.containsKey(currentMapping.get(activeId))) {
                continue;
            }
            unmapped.add(activeId);
        }

        return MigratePreflightResponse.builder()
                .compatible(unmapped.isEmpty())
                .unmappedElements(unmapped)
                .build();
    }

    @Override
    public ValidateBpmnResponse validate(String environment, MultipartFile file) {
        ValidateBpmnResponse response = new ValidateBpmnResponse();
        List<ValidateBpmnResponse.ValidationIssue> errors = new ArrayList<>();
        List<ValidateBpmnResponse.ValidationIssue> warnings = new ArrayList<>();

        validateBpmnFileExtension(file);
        byte[] bytes = readAllBytes(file);
        Document document;
        try {
            document = parseXml(bytes);
        } catch (Exception e) {
            errors.add(new ValidateBpmnResponse.ValidationIssue("BPMN_INVALID_SYNTAX", "Malformed XML Structure", 0,
                    null));
            response.setValid(false);
            response.setErrors(errors);
            response.setWarnings(warnings);
            return response;
        }

        NodeList serviceTasks = document.getElementsByTagNameNS("*", "serviceTask");
        for (int i = 0; i < serviceTasks.getLength(); i++) {
            Element task = (Element) serviceTasks.item(i);
            NodeList taskDefs = task.getElementsByTagNameNS("*", "taskDefinition");
            if (taskDefs.getLength() == 0) {
                errors.add(new ValidateBpmnResponse.ValidationIssue("BPMN_MISSING_JOB_TYPE",
                        "Service task '" + task.getAttribute("name") + "' là thiếu zeebe:taskDefinition type", 0,
                        task.getAttribute("id")));
            }
        }

        response.setValid(errors.isEmpty());
        response.setBpmnProcessId(extractBpmnProcessId(document));
        response.setErrors(errors);
        response.setWarnings(warnings);
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse updateMetadata(String environment, UUID id, UpdateMetadataRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        if (request.getDescription() != null) {
            entity.setDescription(request.getDescription());
        }
        processDefinitionRepository.save(entity);

        syncProcessTags(id, request.getTags());

        auditLogWriter.write(environmentId, "process.tag_update", "process_definition", id.toString(), entity.getName(),
                null, null, null);

        return toBasicResponse(entity);
    }

    @Override
    public List<ReferencedTopicResponse> listReferencedTopics(String environment, UUID id) {
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        ProcessDefinitionVersionEntity latest = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, entity.getLatestVersion())
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

        List<String> jobTypes = extractServiceTaskJobTypes(parseXml(latest.getBpmnContent().getBytes()));
        if (jobTypes.isEmpty())
            return List.of();

        List<TopicEntity> topics = topicRepository.findByEnvironmentIdAndNameIn(environmentId, jobTypes);
        Map<String, TopicEntity> topicByName = topics.stream().collect(Collectors.toMap(TopicEntity::getName, t -> t));

        List<UUID> topicIds = topics.stream().map(TopicEntity::getId).toList();
        Map<UUID, Integer> serviceCountByTopic = new HashMap<>();
        Map<UUID, Integer> onlineCountByTopic = new HashMap<>();
        if (!topicIds.isEmpty()) {
            for (Object[] row : serviceTopicPermissionRepository.countActiveServicesByTopicIds(topicIds)) {
                serviceCountByTopic.put((UUID) row[0], ((Number) row[1]).intValue());
            }
            for (Object[] row : serviceTopicPermissionRepository.countOnlineServicesByTopicIds(topicIds)) {
                onlineCountByTopic.put((UUID) row[0], ((Number) row[1]).intValue());
            }
        }

        List<ReferencedTopicResponse> result = new ArrayList<>();
        for (String jobType : jobTypes) {
            TopicEntity topic = topicByName.get(jobType);
            if (topic != null) {
                result.add(ReferencedTopicResponse.builder()
                        .topicId(topic.getId())
                        .topicName(topic.getName())
                        .firstSeenAt(topic.getCreatedAt())
                        .serviceCount(serviceCountByTopic.getOrDefault(topic.getId(), 0))
                        .onlineServiceCount(onlineCountByTopic.getOrDefault(topic.getId(), 0))
                        .build());
            } else {
                result.add(ReferencedTopicResponse.builder()
                        .topicName(jobType)
                        .serviceCount(0)
                        .onlineServiceCount(0)
                        .build());
            }
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ProcessDefinitionExistsResponse checkExists(String environment, String processKey) {
        UUID environmentId = environmentResolver.resolve(environment);

        // 1. Tìm định nghĩa quy trình chưa bị lưu trữ
        Optional<ProcessDefinitionEntity> processOpt = processDefinitionRepository
                .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, processKey);

        if (processOpt.isEmpty()) {
            return new ProcessDefinitionExistsResponse(processKey, false);
        }

        ProcessDefinitionEntity entity = processOpt.get();
        CurrentUser currentUser = currentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // 2. Chốt chặn bảo mật chống rò rỉ thông tin chéo team (Cross-team information
        // leak)
        // Nếu quy trình tồn tại nhưng người dùng không có quyền quản lý team sở hữu quy
        // trình đó,
        // hệ thống sẽ trả về false thay vì ném lỗi 403 Forbidden để ngăn chặn việc rà
        // quét mã quy trình từ bên ngoài.
        boolean isAuthorized = (scopeTeamIds == null)
                || (entity.getOwnerTeamId() != null && scopeTeamIds.contains(entity.getOwnerTeamId()));

        return new ProcessDefinitionExistsResponse(processKey, isAuthorized);
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<ProcessDefinitionLookupResponse> lookupActiveDefinitions(String environment) {
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = currentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // 1. Kiểm tra từ Redis Cache trước
        String principalId = currentUser.getId().toString();
        String cacheKey = "lookup:pd:" + environmentId + ":" + principalId;
        List<ProcessDefinitionLookupResponse> cachedList = cacheService.get(cacheKey, List.class);
        if (cachedList != null) {
            return cachedList;
        }

        // 2. Gọi qua Repository (Không gọi trực tiếp entityManager)
        List<ProcessDefinitionLookupResponse> result = processDefinitionRepository
                .lookupActiveDefinitions(environmentId, scopeTeamIds, 500);

        // 3. Ghi đệm vào Redis
        cacheService.set(cacheKey, result, Duration.ofSeconds(60));
        return result;
    }

    // -------------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------------

    private UUID resolveEnvironmentId(String environmentName) {
        return environmentResolver.resolve(environmentName);
    }

    private void validateBpmnFileExtension(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".bpmn")) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Tệp bắt buộc phải có đuôi .bpmn");
        }
    }

    private byte[] readAllBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (Exception e) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Không thể đọc nội dung tệp tin");
        }
    }

    private Document parseXml(byte[] bytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX,
                    "Không thể biên dịch cấu trúc XML: " + e.getMessage());
        }
    }

    private String extractBpmnProcessId(Document document) {
        NodeList processes = document.getElementsByTagNameNS("*", "process");
        if (processes.getLength() == 0) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Không tìm thấy thẻ <bpmn:process> hợp lệ");
        }
        return ((Element) processes.item(0)).getAttribute("id");
    }

    private List<String> extractServiceTaskJobTypes(Document document) {
        List<String> jobTypes = new ArrayList<>();
        NodeList serviceTasks = document.getElementsByTagNameNS("*", "serviceTask");
        for (int i = 0; i < serviceTasks.getLength(); i++) {
            Element task = (Element) serviceTasks.item(i);
            NodeList taskDefs = task.getElementsByTagNameNS("*", "taskDefinition");
            if (taskDefs.getLength() == 0) {
                throw BusinessException.of(ErrorCode.BPMN_MISSING_JOB_TYPE,
                        "Service task '" + task.getAttribute("id") + "' thiếu zeebe:taskDefinition type");
            }
            jobTypes.add(((Element) taskDefs.item(0)).getAttribute("type"));
        }
        return jobTypes;
    }

    private Map<String, String[]> extractElementMap(Document document) {
        Map<String, String[]> map = new LinkedHashMap<>();
        NodeList allNodes = document.getElementsByTagName("*");
        for (int i = 0; i < allNodes.getLength(); i++) {
            Element el = (Element) allNodes.item(i);
            String id = el.getAttribute("id");
            if (id != null && !id.isBlank()) {
                map.put(id, new String[] { el.getAttribute("name"), el.getLocalName() });
            }
        }
        return map;
    }

    private byte[] canonicalizeXml(byte[] xmlBytes) {
        try {
            Document document = parseXml(xmlBytes);
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            transformer.setOutputProperty(OutputKeys.INDENT, "no");

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            transformer.transform(new DOMSource(document), new StreamResult(out));
            return out.toByteArray();
        } catch (Exception e) {
            log.warn("XML Canonicalization failed, fallback to raw bytes hash", e);
            return xmlBytes;
        }
    }

    private String sha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private void syncProcessTags(UUID definitionId, List<String> tags) {
        tagRepository.deleteByProcessDefinitionId(definitionId);
        if (tags == null || tags.isEmpty())
            return;

        for (String tagName : tags) {
            String cleanName = tagName.trim().toLowerCase();
            if (cleanName.isEmpty())
                continue;

            TagMasterEntity masterTag = tagMasterRepository.findByName(cleanName)
                    .orElseGet(() -> {
                        TagMasterEntity m = new TagMasterEntity();
                        m.setName(cleanName);
                        return tagMasterRepository.save(m);
                    });

            ProcessTagEntity link = new ProcessTagEntity();
            link.setProcessDefinitionId(definitionId);
            link.setTagMasterId(masterTag.getId());
            link.setCreatedBy(currentUser().getId());
            tagRepository.save(link);
        }
    }

    private ProcessDefinitionResponse toBasicResponse(ProcessDefinitionEntity entity) {
        TeamEntity team = teamRepository.findById(entity.getOwnerTeamId()).orElse(null);
        ProcessDefinitionResponse dto = new ProcessDefinitionResponse();
        dto.setProcessDefinitionId(entity.getId());
        dto.setBpmnProcessId(entity.getBpmnProcessId());
        dto.setName(entity.getName());
        dto.setVersionNumber(entity.getLatestVersion());
        dto.setStatus(entity.getStatus());
        dto.setOwnerTeamId(entity.getOwnerTeamId());
        dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
        return dto;
    }

    private ProcessDefinitionResponse toResponse(ProcessDefinitionEntity entity,
            ProcessDefinitionVersionEntity version) {
        TeamEntity team = teamRepository.findById(entity.getOwnerTeamId()).orElse(null);
        ProcessDefinitionResponse dto = new ProcessDefinitionResponse();
        dto.setProcessDefinitionId(entity.getId());
        dto.setBpmnProcessId(entity.getBpmnProcessId());
        dto.setName(entity.getName());
        dto.setVersionNumber(version.getVersionNumber());
        dto.setZeebeDeploymentKey(version.getZeebeDeploymentKey());
        dto.setZeebeProcessDefinitionKey(version.getZeebeProcessDefinitionKey());
        dto.setStatus(entity.getStatus());
        dto.setOwnerTeamId(entity.getOwnerTeamId());
        dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
        dto.setDeployedBy(version.getDeployedBy());
        dto.setDeployedAt(version.getDeployedAt());
        return dto;
    }

    private CurrentUser currentUser() {
        return authContextService.requireCurrentUser();
    }

    private void writeAuditLog(String action, String resourceType, String resourceId,
            Map<String, Object> before, Map<String, Object> after, String reason) {
        auditLogWriter.write(null, action, resourceType, resourceId, null, before, after, reason);
    }
}