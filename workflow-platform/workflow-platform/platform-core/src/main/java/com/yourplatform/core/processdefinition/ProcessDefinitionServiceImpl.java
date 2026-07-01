package com.yourplatform.core.processdefinition;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.backgroundjob.BackgroundJobEntity;
import com.yourplatform.core.backgroundjob.BackgroundJobRepository;
import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.common.scope.ScopeGuard;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployedProcessResult;
import com.yourplatform.core.processdefinition.dto.*;
import com.yourplatform.core.processinstance.ProcessInstanceRepository;
import com.yourplatform.core.topic.TopicEntity;
import com.yourplatform.core.topic.TopicRepository;
import com.yourplatform.core.user.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
* Implements UC-01 -> UC-12. Delegates BPMN parsing/validation to
* { @link BpmnValidator }, diff computation to { @link BpmnDiffService }, all
* Zeebe interaction to { @link ZeebeCommandService }, and audit writes to
* { @link AuditLogWriter }.
*/
@Service
@RequiredArgsConstructor
public class ProcessDefinitionServiceImpl implements ProcessDefinitionService {

    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ProcessDefinitionVersionRepository processDefinitionVersionRepository;
    private final ProcessTagRepository processTagRepository;
    private final ProcessInstanceRepository processInstanceRepository;
    private final TopicRepository topicRepository;
    private final TeamRepository teamRepository;
    private final BackgroundJobRepository backgroundJobRepository;

    private final BpmnValidator bpmnValidator;
    private final BpmnDiffService bpmnDiffService;
    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ProcessDefinitionResponse deploy(String environment, MultipartFile file, DeployProcessDefinitionRequest request) {
        // Step 1: resolve environment and validate the raw BPMN input
        UUID environmentId = environmentResolver.resolve(environment);
        byte[] content = readBytes(file);
        BpmnValidator.ValidationResult validation = bpmnValidator.validate(content);
        if (!validation.valid()) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "BPMN validation failed", List.copyOf(validation.errors()));
        }
        String bpmnProcessId = validation.bpmnProcessId();

        // Step 2: check ownership conflicts against an existing process key
        Optional<ProcessDefinitionEntity> existing = processDefinitionRepository
        .findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(environmentId, bpmnProcessId);
        if (existing.isPresent() && !existing.get().getOwnerTeamId().equals(request.getOwnerTeamId())) {
            throw BusinessException.of(ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
                "Process key '" + bpmnProcessId + "' already belongs to another team");
        }
        if (teamRepository.findById(request.getOwnerTeamId()).isEmpty()) {
            throw BusinessException.of(ErrorCode.TEAM_NOT_FOUND, "Owner team not found");
        }

        // Step 3: deploy to Zeebe via the shared ZeebeCommandService
        DeployResult deployResult = zeebeCommandService.deployResource(content, file.getOriginalFilename());
        DeployedProcessResult deployedProcess = deployResult.processes().stream()
        .filter(p -> p.bpmnProcessId().equals(bpmnProcessId))
        .findFirst()
        .orElseThrow(() - > BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Zeebe did not return the expected process"));

        // Step 4: upsert process_definitions and insert a new process_definition_versions row
        CurrentUser currentUser = authContextService.requireCurrentUser();
        ProcessDefinitionEntity processDefinition = existing.orElseGet(ProcessDefinitionEntity::new);
        boolean isNewProcess = existing.isEmpty();
        int nextVersionNumber = isNewProcess ? 1 : processDefinition.getLatestVersion() + 1;

        if (isNewProcess) {
            processDefinition.setEnvironmentId(environmentId);
            processDefinition.setBpmnProcessId(bpmnProcessId);
            processDefinition.setOwnerTeamId(request.getOwnerTeamId());
            processDefinition.setStatus("active");
            processDefinition.setCreatedBy(currentUser.getId());
        }
        processDefinition.setName(request.getName());
        processDefinition.setDescription(request.getDescription());
        processDefinition.setLatestVersion(nextVersionNumber);
        processDefinition = processDefinitionRepository.save(processDefinition);

        ProcessDefinitionVersionEntity version = new ProcessDefinitionVersionEntity();
        version.setProcessDefinitionId(processDefinition.getId());
        version.setVersionNumber(nextVersionNumber);
        version.setZeebeDeploymentKey(deployResult.deploymentKey());
        version.setZeebeProcessDefinitionKey(deployedProcess.processDefinitionKey());
        version.setBpmnContent(new String(content));
        version.setBpmnHash(sha256Hex(content));
        version.setDeploySource(request.getDeploySource());
        version.setMigrationPolicy(request.getMigrationPolicy() == null ? "keep_old" : request.getMigrationPolicy());
        version.setDeployedBy(currentUser.getId());
        version.setDeployedAt(OffsetDateTime.now());
        version.setChangeSummary(request.getChangeSummary());
        processDefinitionVersionRepository.save(version);

        // Step 5: replace tags if provided
        if (request.getTags() != null) {
            processTagRepository.deleteByProcessDefinitionId(processDefinition.getId());
            for (String tag : request.getTags()) {
                ProcessTagEntity tagEntity = new ProcessTagEntity();
                tagEntity.setProcessDefinitionId(processDefinition.getId());
                tagEntity.setTag(tag);
                tagEntity.setCreatedBy(currentUser.getId());
                processTagRepository.save(tagEntity);
            }
        }

        // Step 6: auto-create topics discovered from the BPMNs zeebe:taskDefinition types
        for (String jobType : validation.discoveredJobTypes()) {
            if (topicRepository.findByEnvironmentIdAndName(environmentId, jobType).isEmpty()) {
                TopicEntity topic = new TopicEntity();
                topic.setEnvironmentId(environmentId);
                topic.setName(jobType);
                topic.setOwnerTeamId(request.getOwnerTeamId());
                topicRepository.save(topic);
            }
        }

        // Step 7: enqueue migration background job if requested
        if ("migrate".equals(version.getMigrationPolicy()) && !isNewProcess) {
            enqueueMigrationJob(processDefinition.getId(), processDefinition.getLatestVersion() - 1, nextVersionNumber,
                    Map.of(), null, currentUser.getId());
        }

        // Step 8: write the audit log entry
        auditLogWriter.write(environmentId, "process.deploy", "process_definition", processDefinition.getId().toString(),
                processDefinition.getName(), null,
                Map.of("version", nextVersionNumber, "zeebeDeploymentKey", deployResult.deploymentKey(),
                        "zeebeProcessDefinitionKey", deployedProcess.processDefinitionKey()), null);

        // Step 9: build and return the response DTO
        return toResponse(processDefinition, teamRepository.findById(processDefinition.getOwnerTeamId()).orElseThrow(),
                request.getTags(), currentUser.getId(), version.getDeployedAt());
    }

    @Override
    public PageResponse<ProcessDefinitionListItemResponse> list(String environment, Integer page, Integer pageSize, String status,
                                                                  UUID teamId, String search, List<String> tags,
                                                                  String sortBy, String sortDir) {
        // Step 1: resolve environment and current callers scope
        UUID environmentId = environmentResolver.resolve(environment);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<UUID> scopeTeamIds = scopeGuard.resolveTeamFilter(currentUser);

        // Step 2: build the dynamic query specification
        Specification<ProcessDefinitionEntity> spec = (root, query, cb) -> cb.and(
            cb.equal(root.get("environmentId"), environmentId),
            cb.isNull(root.get("archivedAt")));
        if (scopeTeamIds != null) {
            spec = spec.and((root, query, cb) - > root.get("ownerTeamId").in(scopeTeamIds));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("status"), status));
        }
        if (teamId != null) {
            spec = spec.and((root, query, cb) - > cb.equal(root.get("ownerTeamId"), teamId));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) - > cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("bpmnProcessId")), pattern)));
        }

        // Step 3: execute the paginated query
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var pageResult = processDefinitionRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(direction, sortBy)));

        // Step 4: enrich each row with team name, tags and instance/incident counts (batch, avoids N+1)
        List<UUID> ids = pageResult.getContent().stream().map(ProcessDefinitionEntity::getId).collect(Collectors.toList());
        Map<UUID, Long> runningCounts = processInstanceRepository.countByProcessDefinitionIdInAndStatus(ids, "running")
        .stream().collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        Map<UUID, Long> incidentCounts = processInstanceRepository.countOpenIncidentsByProcessDefinitionIdIn(ids)
        .stream().collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        Map<UUID, List<String>> tagsByProcess = processTagRepository.findAllByProcessDefinitionIdIn(ids).stream()
        .collect(Collectors.groupingBy(ProcessTagEntity::getProcessDefinitionId,
                Collectors.mapping(ProcessTagEntity::getTag, Collectors.toList())));

        // Step 5: map to list-item DTOs and return the standard page envelope
        return PageResponse.fromPage(pageResult, entity -> {
                ProcessDefinitionListItemResponse dto = new ProcessDefinitionListItemResponse();
                dto.setId(entity.getId());
                dto.setBpmnProcessId(entity.getBpmnProcessId());
                dto.setName(entity.getName());
                dto.setDescription(entity.getDescription());
                dto.setStatus(entity.getStatus());
                dto.setLatestVersion(entity.getLatestVersion());
                dto.setOwnerTeamId(entity.getOwnerTeamId());
                dto.setOwnerTeamName(teamRepository.findById(entity.getOwnerTeamId()).map(t -> t.getDisplayName()).orElse(null));
                dto.setTags(tagsByProcess.getOrDefault(entity.getId(), List.of()));
                dto.setRunningInstanceCount(runningCounts.getOrDefault(entity.getId(), 0L).intValue());
                dto.setOpenIncidentCount(incidentCounts.getOrDefault(entity.getId(), 0L).intValue());
                dto.setCreatedAt(entity.getCreatedAt());
                dto.setUpdatedAt(entity.getUpdatedAt());
                return dto;
            });
    }

    @Override
    public ProcessDefinitionDetailResponse getById(String environment, UUID id, Boolean includeBpmn, Boolean includeVersions) {
        // Step 1: load the entity and enforce scope
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

        // Step 2: aggregate instance stats grouped by status, from the shadow table
        Map<String, Long> statusCounts = processInstanceRepository.countByProcessDefinitionIdGroupByStatus(id).stream()
        .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));

        // Step 3: optionally load version history
        List<ProcessDefinitionVersionResponse> versions = List.of();
        if (Boolean.TRUE.equals(includeVersions)) {
            versions = processDefinitionVersionRepository.findByProcessDefinitionIdOrderByVersionNumberDesc(id).stream()
            .map(v -> toVersionResponse(v, Boolean.TRUE.equals(includeBpmn) || v.getVersionNumber().equals(entity.getLatestVersion())))
            .collect(Collectors.toList());
        }

        // Step 4: build and return the detail DTO
        ProcessDefinitionDetailResponse response = new ProcessDefinitionDetailResponse();
        response.setId(entity.getId());
        response.setBpmnProcessId(entity.getBpmnProcessId());
        response.setName(entity.getName());
        response.setDescription(entity.getDescription());
        response.setStatus(entity.getStatus());
        response.setLatestVersion(entity.getLatestVersion());
        response.setOwnerTeamId(entity.getOwnerTeamId());
        response.setOwnerTeamName(teamRepository.findById(entity.getOwnerTeamId()).map(t -> t.getDisplayName()).orElse(null));
        response.setTags(processTagRepository.findAllByProcessDefinitionIdIn(List.of(id)).stream()
            .map(ProcessTagEntity::getTag).collect(Collectors.toList()));
        response.setInstanceStats(Map.of(
                "running", statusCounts.getOrDefault("running", 0L),
                "suspended", statusCounts.getOrDefault("suspended", 0L),
                "completed", statusCounts.getOrDefault("completed", 0L),
                "terminated", statusCounts.getOrDefault("terminated", 0L),
                "incident", statusCounts.getOrDefault("incident", 0L)));
        response.setVersions(versions);
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        response.setArchivedAt(entity.getArchivedAt());
        response.setArchivedReason(entity.getArchivedReason());
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse suspend(String environment, UUID id, SuspendProcessDefinitionRequest request) {
        // Step 1: load, scope-check and validate current status
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());
        if (!"active".equals(entity.getStatus())) {
            throw BusinessException.of(ErrorCode.PROCESS_ALREADY_SUSPENDED, "Process is not active");
        }

        // Step 2: update platform DB only — Zeebe has no "suspended definition" concept
        entity.setStatus("suspended");
        processDefinitionRepository.save(entity);

        // Step 3: optionally cascade-suspend running instances at platform level
        int suspendedInstanceCount = 0;
        boolean suspendRunning = request != null && Boolean.TRUE.equals(request.getSuspendRunningInstances());
        if (suspendRunning) {
            suspendedInstanceCount = processInstanceRepository.bulkUpdateStatusByProcessDefinitionIdAndStatus(
                id, "running", "suspended");
        }

        // Step 4: write audit log
        String reason = request == null ? null : request.getReason();
        auditLogWriter.write(environmentId, "process.suspend", "process_definition", id.toString(), entity.getName(),
            Map.of("status", "active"), Map.of("status", "suspended"), reason);

        // Step 5: build response
        ProcessDefinitionResponse response = toResponse(entity, teamRepository.findById(entity.getOwnerTeamId()).orElseThrow(),
            null, currentUser.getId(), OffsetDateTime.now());
        response.setSuspendedInstanceCount(suspendedInstanceCount);
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse activate(String environment, UUID id) {
        // Step 1: load, scope-check and validate current status
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());
        if (!"suspended".equals(entity.getStatus())) {
            throw BusinessException.of(ErrorCode.PROCESS_ALREADY_SUSPENDED, "Process is not suspended");
        }

        // Step 2: reactivate at platform level only
        entity.setStatus("active");
        processDefinitionRepository.save(entity);

        // Step 3: write audit log
        auditLogWriter.write(environmentId, "process.activate", "process_definition", id.toString(), entity.getName(),
            Map.of("status", "suspended"), Map.of("status", "active"), null);

        return toResponse(entity, teamRepository.findById(entity.getOwnerTeamId()).orElseThrow(), null, currentUser.getId(), OffsetDateTime.now());
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse archive(String environment, UUID id, ArchiveProcessDefinitionRequest request) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

        // Step 2: block if there are running instances and force was not requested
        long runningCount = processInstanceRepository.countByProcessDefinitionIdAndStatus(id, "running");
        if (runningCount > 0 && !Boolean.TRUE.equals(request.getForce())) {
            throw BusinessException.of(ErrorCode.INSTANCE_STILL_RUNNING,
                "Process has " + runningCount + " running instance(s)", List.of(runningCount));
        }

        // Step 3: soft-archive — Zeebe is never called, it keeps the definition for history
        entity.setStatus("archived");
        entity.setArchivedAt(OffsetDateTime.now());
        entity.setArchivedBy(currentUser.getId());
        entity.setArchivedReason(request.getReason());
        processDefinitionRepository.save(entity);

        // Step 4: write audit log
        auditLogWriter.write(environmentId, "process.archive", "process_definition", id.toString(), entity.getName(),
            null, Map.of("status", "archived"), request.getReason());

        return toResponse(entity, teamRepository.findById(entity.getOwnerTeamId()).orElseThrow(), null, currentUser.getId(), OffsetDateTime.now());
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse changeOwner(String environment, UUID id, ChangeOwnerRequest request) {
        // Step 1: load process and target team
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        var team = teamRepository.findById(request.getOwnerTeamId())
        .orElseThrow(() - > BusinessException.of(ErrorCode.TEAM_NOT_FOUND, "Team not found"));

        // Step 2: update owner
        UUID previousTeamId = entity.getOwnerTeamId();
        entity.setOwnerTeamId(request.getOwnerTeamId());
        processDefinitionRepository.save(entity);

        // Step 3: write audit log
        auditLogWriter.write(environmentId, "process.owner_change", "process_definition", id.toString(), entity.getName(),
            Map.of("ownerTeamId", previousTeamId), Map.of("ownerTeamId", request.getOwnerTeamId()), null);

        return toResponse(entity, team, null, authContextService.requireCurrentUser().getId(), OffsetDateTime.now());
    }

    @Override
    public VersionDiffResponse diffVersions(String environment, UUID id, Integer fromVersion, Integer toVersion) {
        // Step 1: resolve environment and load both BPMN version contents
        UUID environmentId = environmentResolver.resolve(environment);
        loadOrThrow(environmentId, id);
        ProcessDefinitionVersionEntity from = processDefinitionVersionRepository.findByProcessDefinitionIdAndVersionNumber(id, fromVersion)
        .orElseThrow(() - > BusinessException.of(ErrorCode.VERSION_NOT_FOUND, "from_version not found"));
        ProcessDefinitionVersionEntity to = processDefinitionVersionRepository.findByProcessDefinitionIdAndVersionNumber(id, toVersion)
        .orElseThrow(() - > BusinessException.of(ErrorCode.VERSION_NOT_FOUND, "to_version not found"));

        // Step 2: delegate the actual diff computation to BpmnDiffService (on-the-fly, not persisted)
        return bpmnDiffService.diff(fromVersion, toVersion, from.getBpmnContent(), to.getBpmnContent());
    }

    @Override
    @Transactional
    public BackgroundJobResponse migrate(String environment, UUID id, MigrateProcessDefinitionRequest request) {
        // Step 1: resolve environment and load source/target versions
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        ProcessDefinitionVersionEntity targetVersion = processDefinitionVersionRepository
        .findByProcessDefinitionIdAndVersionNumber(id, request.getTargetVersion())
        .orElseThrow(() - > BusinessException.of(ErrorCode.VERSION_NOT_FOUND, "target_version not found"));

        // Step 2: build the element mapping — auto-generate by matching element ids when not supplied
        Map<String, String> mapping = new HashMap<>();
        if (request.getElementMapping() != null) {
            request.getElementMapping().forEach(m -> mapping.put(m.getFromElementId(), m.getToElementId()));
        }
        else {
            mapping = bpmnDiffService.autoMapElements(entity.getLatestVersion(), request.getTargetVersion(), id);
        }

        // Step 3: validate every currently-active element has a mapping entry
        List<String> activeElementIds = processInstanceRepository.findDistinctActiveElementIdsForProcessDefinition(id);
        List<String> unmapped = activeElementIds.stream().filter(e -> !mapping.containsKey(e)).collect(Collectors.toList());
        if (!unmapped.isEmpty()) {
            throw BusinessException.of(ErrorCode.MIGRATION_MAPPING_INCOMPLETE,
                "Missing mapping for active elements: " + unmapped);
        }

        // Step 4: enqueue the async migration background job (worker performs the per-instance Zeebe calls)
        CurrentUser currentUser = authContextService.requireCurrentUser();
        long estimatedCount = request.getInstanceFilter() != null && request.getInstanceFilter().getInstanceIds() != null
        ? request.getInstanceFilter().getInstanceIds().size()
        : processInstanceRepository.countByProcessDefinitionIdAndStatus(id, "running");
        BackgroundJobEntity job = enqueueMigrationJob(id, entity.getLatestVersion(), request.getTargetVersion(),
            mapping, request.getInstanceFilter(), currentUser.getId());

        return new BackgroundJobResponse(job.getId(), job.getJobType(), job.getStatus(), null, null,
            job.getCreatedAt(), job.getCompletedAt());
    }

    @Override
    public ValidateBpmnResponse validate(String environment, MultipartFile file) {
        // Step 1: run the same validation pipeline as deploy(), without persisting anything (dry-run)
        byte[] content = readBytes(file);
        BpmnValidator.ValidationResult result = bpmnValidator.validate(content);

        ValidateBpmnResponse response = new ValidateBpmnResponse();
        response.setValid(result.valid());
        response.setBpmnProcessId(result.bpmnProcessId());
        response.setErrors(result.errors());
        response.setWarnings(result.warnings());
        return response;
    }

    @Override
    @Transactional
    public ProcessDefinitionResponse updateMetadata(String environment, UUID id, UpdateMetadataRequest request) {
        // Step 1: load and scope-check
        UUID environmentId = environmentResolver.resolve(environment);
        ProcessDefinitionEntity entity = loadOrThrow(environmentId, id);
        CurrentUser currentUser = authContextService.requireCurrentUser();
        scopeGuard.assertInScope(currentUser, entity.getOwnerTeamId());

        // Step 2: update description if provided
        if (request.getDescription() != null) {
            entity.setDescription(request.getDescription());
            processDefinitionRepository.save(entity);
        }

        // Step 3: replace tags if provided
        if (request.getTags() != null) {
            processTagRepository.deleteByProcessDefinitionId(id);
            for (String tag : request.getTags()) {
                ProcessTagEntity tagEntity = new ProcessTagEntity();
                tagEntity.setProcessDefinitionId(id);
                tagEntity.setTag(tag);
                tagEntity.setCreatedBy(currentUser.getId());
                processTagRepository.save(tagEntity);
            }
        }

        // Step 4: write audit log
        auditLogWriter.write(environmentId, "process.tag_update", "process_definition", id.toString(), entity.getName(),
            null, Map.of("tags", request.getTags() == null ? List.of() : request.getTags()), null);

        return toResponse(entity, teamRepository.findById(entity.getOwnerTeamId()).orElseThrow(),
            request.getTags(), currentUser.getId(), OffsetDateTime.now());
    }

    // ---------------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------------

    private ProcessDefinitionEntity loadOrThrow(UUID environmentId, UUID id) {
        return processDefinitionRepository.findByIdAndEnvironmentId(id, environmentId)
        .orElseThrow(() - > BusinessException.of(ErrorCode.PROCESS_NOT_FOUND, "Process definition not found"));
    }

    private BackgroundJobEntity enqueueMigrationJob(UUID processDefinitionId, int fromVersion, int toVersion,
        Map<String, String> mapping, Object instanceFilter, UUID createdBy) {
        try {
            BackgroundJobEntity job = new BackgroundJobEntity();
            job.setJobType("instance_migrate");
            job.setStatus("queued");
            job.setPayload(objectMapper.writeValueAsString(Map.of(
                        "processDefinitionId", processDefinitionId, "fromVersion", fromVersion, "toVersion", toVersion,
                        "elementMapping", mapping, "instanceFilter", instanceFilter == null ? Map.of() : instanceFilter)));
            job.setCreatedBy(createdBy);
            job.setCreatedAt(OffsetDateTime.now());
            return backgroundJobRepository.save(job);
        }
        catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to enqueue migration job");
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            if (file.isEmpty() || !Objects.requireNonNull(file.getOriginalFilename()).endsWith(".bpmn")) {
                throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "File must have a .bpmn extension");
            }
            return file.getBytes();
        }
        catch (java.io.IOException ex) {
            throw BusinessException.of(ErrorCode.BPMN_INVALID_SYNTAX, "Failed to read uploaded file");
        }
    }

    private String sha256Hex(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content);
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        }
        catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to hash BPMN content");
        }
    }

    private ProcessDefinitionResponse toResponse(ProcessDefinitionEntity entity, com.yourplatform.core.user.TeamEntity team,
        List<String> tags, UUID deployedBy, OffsetDateTime deployedAt) {
        ProcessDefinitionResponse response = new ProcessDefinitionResponse();
        response.setProcessDefinitionId(entity.getId());
        response.setBpmnProcessId(entity.getBpmnProcessId());
        response.setName(entity.getName());
        response.setVersionNumber(entity.getLatestVersion());
        response.setStatus(entity.getStatus());
        response.setOwnerTeamId(entity.getOwnerTeamId());
        response.setOwnerTeamName(team.getDisplayName());
        response.setTags(tags == null ? List.of() : tags);
        response.setDeployedBy(deployedBy);
        response.setDeployedAt(deployedAt);
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    private ProcessDefinitionVersionResponse toVersionResponse(ProcessDefinitionVersionEntity v, boolean includeBpmn) {
        ProcessDefinitionVersionResponse dto = new ProcessDefinitionVersionResponse();
        dto.setVersionNumber(v.getVersionNumber());
        dto.setZeebeDeploymentKey(v.getZeebeDeploymentKey());
        dto.setZeebeProcessDefinitionKey(v.getZeebeProcessDefinitionKey());
        dto.setDeploySource(v.getDeploySource());
        dto.setDeployedBy(v.getDeployedBy());
        dto.setDeployedAt(v.getDeployedAt());
        dto.setChangeSummary(v.getChangeSummary());
        dto.setBpmnContent(includeBpmn ? v.getBpmnContent() : null);
        return dto;
    }
}
