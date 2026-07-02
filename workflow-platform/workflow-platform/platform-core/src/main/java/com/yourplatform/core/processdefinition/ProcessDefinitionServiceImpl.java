package com.yourplatform.core.processdefinition;

import com.yourplatform.core.backgroundjob.BackgroundJobEntity;
import com.yourplatform.core.backgroundjob.BackgroundJobRepository;
import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.yourplatform.core.processdefinition.dto.*;
import com.yourplatform.core.processinstance.ProcessInstanceElementRepository;
import com.yourplatform.core.user.TeamEntity;
import com.yourplatform.core.user.TeamRepository;
import com.yourplatform.core.user.UserEntity;
import com.yourplatform.core.user.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import java.time.ZoneOffset;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service implementation for managing process definitions.
 */
@Service
@RequiredArgsConstructor
public class ProcessDefinitionServiceImpl implements ProcessDefinitionService {

    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ProcessDefinitionVersionRepository versionRepository;
    private final ProcessTagRepository tagRepository;
    private final ProcessInstanceElementRepository elementRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final BackgroundJobRepository backgroundJobRepository;

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final com.yourplatform.core.infrastructure.security.AuthContextService authContextService;
    private final com.yourplatform.core.common.audit.AuditLogWriter auditLogWriter;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public ProcessDefinitionResponse deploy(String environment, MultipartFile file,
            DeployProcessDefinitionRequest request) {
        UUID environmentId = resolveEnvironmentId(environment);

        // Step 1: Validate file extension
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".bpmn")) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "File must have a .bpmn extension");
        }

        // Step 2: Parse XML bytes
        byte[] fileBytes = readAllBytes(file);
        org.w3c.dom.Document document = parseXml(fileBytes);
        String bpmnProcessId = extractBpmnProcessId(document);
        List<String> jobTypes = extractServiceTaskJobTypes(document);

        // Step 3: Enforce ownership team consistency checks
        Optional<ProcessDefinitionEntity> existing = processDefinitionRepository
                .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, bpmnProcessId);
        if (existing.isPresent() && !existing.get().getOwnerTeamId().equals(request.getOwnerTeamId())) {
            throw BusinessException.of(ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
                    "bpmn_process_id already belongs to a different team");
        }
        TeamEntity ownerTeam = teamRepository.findById(request.getOwnerTeamId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.TEAM_NOT_FOUND));

        // Step 4: Dispatch DeployResourceCommand
        DeployResult deployResult = zeebeCommandService.deployResource(fileBytes, filename);

        // Step 5: Upsert the parent process definition entity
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

        // Step 6: Extract matching target key from deploy results nested processes list
        long deployedKey = deployResult.processes().stream()
                .filter(p -> p.bpmnProcessId().equals(bpmnProcessId))
                .mapToLong(p -> p.processDefinitionKey())
                .findFirst()
                .orElse(0L);

        // Step 7: Detect if Zeebe kept the same internal version
        boolean zeebeVersionSame = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(processDefinition.getId(),
                        processDefinition.getLatestVersion() - 1)
                .map(v -> v.getZeebeProcessDefinitionKey().equals(deployResult.processes().stream()
                        .filter(p -> p.bpmnProcessId().equals(bpmnProcessId))
                        .map(p -> p.processDefinitionKey())
                        .findFirst().orElse(0L)))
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
        version.setBpmnHash(sha256(fileBytes));
        version.setDeploySource(request.getDeploySource());
        version.setMigrationPolicy(request.getMigrationPolicy() == null ? "keep_old" : request.getMigrationPolicy());
        version.setDeployedBy(currentUser().getId());
        version.setDeployedAt(Instant.now());
        version.setChangeSummary(changeSummary);
        versionRepository.save(version);

        // Step 8: Rebuild tags association lists
        if (request.getTags() != null) {
            tagRepository.deleteByProcessDefinitionId(processDefinition.getId());
            for (String tag : request.getTags()) {
                ProcessTagEntity tagEntity = new ProcessTagEntity();
                tagEntity.setProcessDefinitionId(processDefinition.getId());
                tagEntity.setTag(tag);
                tagEntity.setCreatedBy(currentUser().getId());
                tagEntity.setCreatedAt(Instant.now());
                tagRepository.save(tagEntity);
            }
        }

        // Step 9: Auto-register newly discovered task definition topics
        for (String jobType : jobTypes) {
            entityManager.createNativeQuery(
                    "INSERT INTO topics (id, environment_id, name, created_at, updated_at) " +
                            "VALUES (gen_random_uuid(), :envId, :name, now(), now()) ON CONFLICT DO NOTHING")
                    .setParameter("envId", environmentId)
                    .setParameter("name", jobType)
                    .executeUpdate();
        }

        // Step 10: Queue background migration if policy dictates
        if ("migrate".equals(request.getMigrationPolicy()) && !isNewProcess) {
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("instance_migrate");
            job.setStatus("queued");
            job.setPayload(Map.of("processDefinitionId", processDefinition.getId().toString(),
                    "targetVersion", processDefinition.getLatestVersion()));
            job.setCreatedBy(currentUser().getId());
            job.setCreatedAt(Instant.now());
            backgroundJobRepository.save(job);
        }

        // Step 11: Write event into the system audit trail
        writeAuditLog("process.deploy", "process_definition", processDefinition.getId().toString(),
                null, Map.of("version", version.getVersionNumber(), "zeebeProcessDefinitionKey", deployedKey), null);

        return toResponse(processDefinition, version);
    }

    @Override
    public PageResponse<ProcessDefinitionListItemResponse> list(String environment, Integer page, Integer pageSize,
            String status, UUID teamId, String search, List<String> tags, String sortBy, String sortDir) {
        // Step 1: Resolve the environment context and fetch current user details
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = currentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: Build the dynamic specification for loading process definitions
        org.springframework.data.jpa.domain.Specification<ProcessDefinitionEntity> spec = (root, query, cb) -> cb
                .equal(root.get("environmentId"), environmentId);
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

        // Step 3: Run the database query with sorting parameters
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = processDefinitionRepository.findAll(spec,
                PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));

        // Step 4: Map each entity and construct paged list item Response
        return PageResponse.fromPage(pageResult, entity -> {
            TeamEntity team = teamRepository.findById(entity.getOwnerTeamId()).orElse(null);
            ProcessDefinitionListItemResponse dto = new ProcessDefinitionListItemResponse();
            dto.setId(entity.getId());
            dto.setBpmnProcessId(entity.getBpmnProcessId());
            dto.setName(entity.getName());
            dto.setDescription(entity.getDescription());
            dto.setStatus(entity.getStatus());
            dto.setLatestVersion(entity.getLatestVersion());
            dto.setOwnerTeamId(entity.getOwnerTeamId());
            dto.setOwnerTeamName(team == null ? null : team.getDisplayName());
            dto.setTags(tagRepository.findAllByProcessDefinitionIdIn(List.of(entity.getId())).stream()
                    .map(ProcessTagEntity::getTag).collect(Collectors.toList()));
            dto.setCreatedAt(entity.getCreatedAt());
            dto.setUpdatedAt(entity.getUpdatedAt());
            return dto;
        });
    }

    @Override
    public ProcessDefinitionDetailResponse getById(String environment, UUID id, Boolean includeBpmn,
            Boolean includeVersions) {
        // Step 1: Load targeted entity and verify permissions
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        // Step 2: Load status counts using native SQL aggregation query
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

        // Step 3: Populate version lists with proper UTC offset timestamps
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

                if (v.getDeployedAt() != null) {
                    vr.setDeployedAt(v.getDeployedAt().atOffset(ZoneOffset.UTC));
                }

                vr.setChangeSummary(v.getChangeSummary());
                vr.setBpmnContent(Boolean.TRUE.equals(includeBpmn) || v.getVersionNumber() == entity.getLatestVersion()
                        ? v.getBpmnContent()
                        : null);
                versions.add(vr);
            }
        }

        // Step 4: Map properties and construct response payload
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
        dto.setTags(tagRepository.findAllByProcessDefinitionIdIn(List.of(id)).stream()
                .map(ProcessTagEntity::getTag).collect(Collectors.toList()));
        dto.setInstanceStats(instanceStats);
        dto.setVersions(versions);
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        if (entity.getArchivedAt() != null) {
            dto.setArchivedAt(entity.getArchivedAt().atOffset(ZoneOffset.UTC));
        }
        dto.setArchivedReason(entity.getArchivedReason());
        return dto;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse suspend(String environment, UUID id, SuspendProcessDefinitionRequest request) {
        // Step 1: Load and verify definition is active
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());
        if (!"active".equals(entity.getStatus())) {
            throw BusinessException.of(ErrorCode.PROCESS_ALREADY_SUSPENDED);
        }

        // Step 2: Apply soft suspend in database (bypasses Zeebe)
        entity.setStatus("suspended");
        processDefinitionRepository.save(entity);

        // Step 3: Cascading-suspend active process instances of this definition in
        // database
        int suspendedCount = 0;
        if (request != null && Boolean.TRUE.equals(request.getSuspendRunningInstances())) {
            suspendedCount = entityManager.createNativeQuery(
                    "UPDATE process_instances SET status='suspended' WHERE process_definition_id = :id AND status = 'running'")
                    .setParameter("id", id).executeUpdate();
        }

        // Step 4: Write audit log
        writeAuditLog("process.suspend", "process_definition", id.toString(), null, null,
                request != null ? request.getReason() : null);

        // Step 5: Construct response payload with suspendedInstanceCount
        ProcessDefinitionResponse response = toBasicResponse(entity);
        response.setSuspendedInstanceCount(suspendedCount);
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse activate(String environment, UUID id) {
        // Step 1: Load and verify definition is suspended
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());
        if (!"suspended".equals(entity.getStatus())) {
            throw BusinessException.of(ErrorCode.PROCESS_ALREADY_SUSPENDED, "Process is not suspended");
        }

        // Step 2: Apply active status in database (bypasses Zeebe)
        entity.setStatus("active");
        processDefinitionRepository.save(entity);

        // Step 3: Write event into audit trail
        writeAuditLog("process.activate", "process_definition", id.toString(), null, null, null);
        return toBasicResponse(entity);
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse archive(String environment, UUID id, ArchiveProcessDefinitionRequest request) {
        // Step 1: Resolve the target environment context and verify user permissions
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        // Step 2: Guard against orphaning active instances unless forced by request
        long runningCount = ((Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM process_instances WHERE process_definition_id = :id AND status = 'running'")
                .setParameter("id", id).getSingleResult()).longValue();
        if (runningCount > 0 && !Boolean.TRUE.equals(request.getForce())) {
            throw new BusinessException(ErrorCode.INSTANCE_STILL_RUNNING,
                    "Process still has " + runningCount + " running instance(s)", List.of(runningCount));
        }

        // Step 3: Archive the process definition state in database (soft-delete)
        entity.setStatus("archived");
        entity.setArchivedAt(Instant.now());
        entity.setArchivedBy(currentUser().getId());
        entity.setArchivedReason(request.getReason());
        processDefinitionRepository.save(entity);

        // Step 4: Write the archiving event into the system audit trail
        writeAuditLog("process.archive", "process_definition", id.toString(), null, null, request.getReason());

        // Step 5: Convert and return the updated basic response payload
        return toBasicResponse(entity);
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse changeOwner(String environment, UUID id, ChangeOwnerRequest request) {
        // Step 1: Load and verify definition
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));

        // Step 2: Load target team
        TeamEntity targetTeam = teamRepository.findById(request.getOwnerTeamId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.TEAM_NOT_FOUND));

        // Step 3: Apply ownership change in database
        UUID oldOwnerTeamId = entity.getOwnerTeamId();
        entity.setOwnerTeamId(request.getOwnerTeamId());
        processDefinitionRepository.save(entity);

        // Step 4: Log ownership changes to the audit trail
        writeAuditLog("process.owner_change", "process_definition", id.toString(),
                Map.of("owner_team_id", oldOwnerTeamId), Map.of("owner_team_id", request.getOwnerTeamId()), null);

        ProcessDefinitionResponse response = toBasicResponse(entity);
        response.setOwnerTeamName(targetTeam.getDisplayName());
        return response;
    }

    @Override
    public VersionDiffResponse diffVersions(String environment, UUID id, Integer fromVersion, Integer toVersion) {
        // Step 1: Load BPMN content of target versions
        ProcessDefinitionVersionEntity fromEntity = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, fromVersion)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));
        ProcessDefinitionVersionEntity toEntity = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, toVersion)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

        // Step 2: Extract BPMN element tags into Map structures
        Map<String, String[]> elementsFrom = extractElementMap(
                parseXml(fromEntity.getBpmnContent().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        Map<String, String[]> elementsTo = extractElementMap(
                parseXml(toEntity.getBpmnContent().getBytes(java.nio.charset.StandardCharsets.UTF_8)));

        // Step 3: Evaluate added, removed, and modified element sets using ElementInfo
        // DTO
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

        // Step 4: Map and construct the final version diff response payload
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
        // Step 1: Load and verify definition and target version
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        ProcessDefinitionVersionEntity targetVersion = versionRepository
                .findByProcessDefinitionIdAndVersionNumber(id, request.getTargetVersion())
                .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));

        // Step 2: Establish element migration plan details
        Map<String, String> mapping = new HashMap<>();
        if (request.getElementMapping() != null && !request.getElementMapping().isEmpty()) {
            request.getElementMapping().forEach(m -> mapping.put(m.getFromElementId(), m.getToElementId()));
        } else {
            ProcessDefinitionVersionEntity sourceVersion = versionRepository
                    .findByProcessDefinitionIdAndVersionNumber(id, entity.getLatestVersion())
                    .orElseThrow(() -> BusinessException.of(ErrorCode.VERSION_NOT_FOUND));
            Set<String> sourceIds = extractElementMap(
                    parseXml(sourceVersion.getBpmnContent().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                    .keySet();
            Set<String> targetIds = extractElementMap(
                    parseXml(targetVersion.getBpmnContent().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                    .keySet();
            for (String elementId : sourceIds) {
                if (targetIds.contains(elementId)) {
                    mapping.put(elementId, elementId);
                }
            }
        }

        // Step 3: Validate element consistency across scopes
        List<String> activeElementIds = elementRepository.findByProcessInstanceIdOrderByEnteredAtAsc(id).stream()
                .map(com.yourplatform.core.processinstance.ProcessInstanceElementEntity::getElementId)
                .distinct().toList();
        for (String activeId : activeElementIds) {
            if (!mapping.containsKey(activeId)) {
                throw BusinessException.of(ErrorCode.MIGRATION_MAPPING_INCOMPLETE,
                        "No mapping found for active element: " + activeId);
            }
        }

        // Step 4: Evaluate the estimated active instance count in target scope
        long estimatedCount;
        if (request.getInstanceFilter() != null && request.getInstanceFilter().getInstanceIds() != null) {
            estimatedCount = request.getInstanceFilter().getInstanceIds().size();
        } else {
            estimatedCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM process_instances WHERE process_definition_id = :id AND status = 'running'")
                    .setParameter("id", id).getSingleResult()).longValue();
        }

        // Step 5: Enqueue a background migration job
        BackgroundJobEntity job = new BackgroundJobEntity();
        job.setJobType("instance_migrate");
        job.setStatus("queued");
        job.setPayload(Map.of(
                "processDefinitionId", id.toString(),
                "fromVersion", entity.getLatestVersion(),
                "toVersion", request.getTargetVersion(),
                "elementMapping", mapping,
                "instanceFilter", request.getInstanceFilter() == null ? Map.of() : request.getInstanceFilter()));
        job.setCreatedBy(currentUser().getId());
        job.setCreatedAt(Instant.now());
        job = backgroundJobRepository.save(job);

        // Step 6: Map to standard BackgroundJobResponse using builder to pass estimated
        // count via result map
        return BackgroundJobResponse.builder()
                .id(job.getId())
                .jobType("instance_migrate")
                .status("queued")
                .result(Map.of("estimatedInstanceCount", (int) estimatedCount))
                .createdAt(job.getCreatedAt() != null ? job.getCreatedAt().atOffset(ZoneOffset.UTC) : null)
                .build();
    }

    @Override
    public ValidateBpmnResponse validate(String environment, MultipartFile file) {
        // Step 1: Initialize response validation logs list
        ValidateBpmnResponse response = new ValidateBpmnResponse();
        List<ValidateBpmnResponse.ValidationIssue> errors = new ArrayList<>();
        List<ValidateBpmnResponse.ValidationIssue> warnings = new ArrayList<>();

        // Step 2: Validate file extension
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".bpmn")) {
            errors.add(ValidateBpmnResponse.ValidationIssue.builder()
                    .code("BPMN_INVALID_SYNTAX")
                    .message("File must have a .bpmn extension")
                    .build());
            response.setValid(false);
            response.setErrors(errors);
            response.setWarnings(warnings);
            return response;
        }

        // Step 3: Parse BPMN XML bytes
        byte[] bytes = readAllBytes(file);
        org.w3c.dom.Document document;
        try {
            document = parseXml(bytes);
        } catch (Exception e) {
            errors.add(ValidateBpmnResponse.ValidationIssue.builder()
                    .code("BPMN_INVALID_SYNTAX")
                    .message(e.getMessage() == null ? "Malformed XML" : e.getMessage())
                    .build());
            response.setValid(false);
            response.setErrors(errors);
            response.setWarnings(warnings);
            return response;
        }

        // Step 4: Validate service task definitions
        org.w3c.dom.NodeList serviceTasks = document.getElementsByTagNameNS("*", "serviceTask");
        for (int i = 0; i < serviceTasks.getLength(); i++) {
            org.w3c.dom.Element task = (org.w3c.dom.Element) serviceTasks.item(i);
            org.w3c.dom.NodeList taskDefs = task.getElementsByTagNameNS("*", "taskDefinition");
            if (taskDefs.getLength() == 0) {
                errors.add(ValidateBpmnResponse.ValidationIssue.builder()
                        .code("BPMN_MISSING_JOB_TYPE")
                        .message("Service task is missing zeebe:taskDefinition type")
                        .elementId(task.getAttribute("id"))
                        .build());
            }
        }

        // Step 5: Check exclusive gateway warning triggers
        org.w3c.dom.NodeList gateways = document.getElementsByTagNameNS("*", "exclusiveGateway");
        for (int i = 0; i < gateways.getLength(); i++) {
            org.w3c.dom.Element gateway = (org.w3c.dom.Element) gateways.item(i);
            warnings.add(ValidateBpmnResponse.ValidationIssue.builder()
                    .code("GATEWAY_NO_CONDITION_CHECK")
                    .message("Verify all outgoing sequence flows have conditions")
                    .elementId(gateway.getAttribute("id"))
                    .build());
        }

        // Step 6: Construct and return the validation report DTO
        String bpmnProcessId = extractBpmnProcessId(document);
        response.setValid(errors.isEmpty());
        response.setBpmnProcessId(bpmnProcessId);
        response.setErrors(errors);
        response.setWarnings(warnings);
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse updateMetadata(String environment, UUID id, UpdateMetadataRequest request) {
        // Step 1: Load and verify definition
        UUID environmentId = resolveEnvironmentId(environment);
        ProcessDefinitionEntity entity = processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        scopeGuard.assertInScope(currentUser(), entity.getOwnerTeamId());

        // Step 2: Apply description updates in database
        if (request.getDescription() != null) {
            entity.setDescription(request.getDescription());
        }
        processDefinitionRepository.save(entity);

        // Step 3: Rebuild associated tags list
        if (request.getTags() != null) {
            tagRepository.deleteByProcessDefinitionId(id);
            for (String tag : request.getTags()) {
                ProcessTagEntity tagEntity = new ProcessTagEntity();
                tagEntity.setProcessDefinitionId(id);
                tagEntity.setTag(tag);
                tagEntity.setCreatedBy(currentUser().getId());
                tagEntity.setCreatedAt(Instant.now());
                tagRepository.save(tagEntity);
            }
        }

        // Step 4: Write metadata update to system audit trail
        writeAuditLog("process.tag_update", "process_definition", id.toString(), null, null, null);

        return toBasicResponse(entity);
    }

    // -------------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------------

    private UUID resolveEnvironmentId(String environmentName) {
        // Step 1: Resolve targeted environment ID using SQL query
        return (UUID) entityManager.createNativeQuery("SELECT id FROM environments WHERE name = :name")
                .setParameter("name", environmentName).getSingleResult();
    }

    private byte[] readAllBytes(MultipartFile file) {
        // Step 1: Extract binary data streams from multipart file upload
        try {
            return file.getBytes();
        } catch (Exception e) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Unable to read uploaded file");
        }
    }

    private org.w3c.dom.Document parseXml(byte[] bytes) {
        // Step 1: Configure safe XML builder factory and parse document nodes
        try {
            javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Failed to parse BPMN XML: " + e.getMessage());
        }
    }

    private String extractBpmnProcessId(org.w3c.dom.Document document) {
        // Step 1: Extract BPMN process ID from parsed XML tree
        org.w3c.dom.NodeList processes = document.getElementsByTagNameNS("*", "process");
        if (processes.getLength() == 0) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "No <bpmn:process> element found");
        }
        return ((org.w3c.dom.Element) processes.item(0)).getAttribute("id");
    }

    private List<String> extractServiceTaskJobTypes(org.w3c.dom.Document document) {
        // Step 1: Search and parse task definitions types within XML elements
        List<String> jobTypes = new ArrayList<>();
        org.w3c.dom.NodeList serviceTasks = document.getElementsByTagNameNS("*", "serviceTask");
        for (int i = 0; i < serviceTasks.getLength(); i++) {
            org.w3c.dom.Element task = (org.w3c.dom.Element) serviceTasks.item(i);
            org.w3c.dom.NodeList taskDefs = task.getElementsByTagNameNS("*", "taskDefinition");
            if (taskDefs.getLength() == 0) {
                throw BusinessException.of(ErrorCode.BPMN_MISSING_JOB_TYPE,
                        "Service task '" + task.getAttribute("id") + "' is missing zeebe:taskDefinition type");
            }
            jobTypes.add(((org.w3c.dom.Element) taskDefs.item(0)).getAttribute("type"));
        }
        return jobTypes;
    }

    private Map<String, String[]> extractElementMap(org.w3c.dom.Document document) {
        // Step 1: Compile all ID-based element definitions to Map structure
        Map<String, String[]> map = new LinkedHashMap<>();
        org.w3c.dom.NodeList allNodes = document.getElementsByTagName("*");
        for (int i = 0; i < allNodes.getLength(); i++) {
            org.w3c.dom.Element el = (org.w3c.dom.Element) allNodes.item(i);
            String id = el.getAttribute("id");
            if (id != null && !id.isBlank()) {
                map.put(id, new String[] { el.getAttribute("name"), el.getLocalName() });
            }
        }
        return map;
    }

    private String sha256(byte[] content) {
        // Step 1: Generate SHA-256 binary hash digest
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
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

    private String toCamelCase(String snake) {
        // Step 1: Map snake_case to camelCase
        String[] parts = snake.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.toString();
    }

    private void writeAuditLog(String action, String resourceType, String resourceId,
            Map<String, Object> before, Map<String, Object> after, String reason) {
        // Step 1: Execute insert query to persist audit log record
        entityManager.createNativeQuery(
                "INSERT INTO audit_logs (id, actor_type, actor_user_id, action, resource_type, resource_id, " +
                        "before_state, after_state, reason, created_at) VALUES " +
                        "(gen_random_uuid(), 'user', :userId, :action, :resourceType, :resourceId, " +
                        "CAST(:before AS jsonb), CAST(:after AS jsonb), :reason, now())")
                .setParameter("userId", currentUser().getId())
                .setParameter("action", action)
                .setParameter("resourceType", resourceType)
                .setParameter("resourceId", resourceId)
                .setParameter("before", toJson(before))
                .setParameter("after", toJson(after))
                .setParameter("reason", reason)
                .executeUpdate();
    }

    private String toJson(Map<String, Object> map) {
        // Step 1: Serialize Map payload to JSON string representation
        if (map == null)
            return null;
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }

    private ProcessDefinitionResponse toBasicResponse(ProcessDefinitionEntity entity) {
        // Step 1: Map plain fields to ProcessDefinitionResponse DTO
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
        // Step 1: Map fields to detailed ProcessDefinitionResponse DTO converting
        // timestamps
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
        dto.setTags(tagRepository.findAllByProcessDefinitionIdIn(List.of(entity.getId())).stream()
                .map(ProcessTagEntity::getTag).collect(Collectors.toList()));
        dto.setDeployedBy(version.getDeployedBy());

        if (version.getDeployedAt() != null) {
            dto.setDeployedAt(version.getDeployedAt().atOffset(ZoneOffset.UTC));
        }
        return dto;
    }

    private CurrentUser currentUser() {
        // Step 1: Retrieve current authenticated user context
        return authContextService.requireCurrentUser();
    }
}