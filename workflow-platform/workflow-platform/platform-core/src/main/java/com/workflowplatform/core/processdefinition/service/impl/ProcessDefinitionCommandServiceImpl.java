package com.workflowplatform.core.processdefinition.service.impl;

import com.workflowplatform.core.processdefinition.dto.request.ActivateProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ArchiveProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ChangeOwnerRequest;
import com.workflowplatform.core.processdefinition.dto.request.MigrateProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.SuspendProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.UnarchiveProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.UpdateMetadataRequest;
import com.workflowplatform.core.processdefinition.dto.response.MigrationRequestResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionSummaryResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTagEntity;
import com.workflowplatform.core.processdefinition.entity.TagMasterEntity;
import com.workflowplatform.core.processdefinition.integration.BackgroundJobPort;
import com.workflowplatform.core.processdefinition.integration.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.integration.ProcessInstanceBulkActionPort;
import com.workflowplatform.core.processdefinition.integration.ProcessInstanceCounterPort;
import com.workflowplatform.core.processdefinition.integration.TeamLookupPort;
import com.workflowplatform.core.processdefinition.mapper.ProcessDefinitionMapper;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTagRepository;
import com.workflowplatform.core.processdefinition.repository.TagMasterRepository;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProcessDefinitionCommandServiceImpl implements ProcessDefinitionCommandService {

  private static final long UNARCHIVE_GRACE_PERIOD_DAYS = 30;
  private static final int MAX_TAGS_COUNT = 20;

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionVersionRepository versionRepository;
  private final ProcessTagRepository processTagRepository;
  private final TagMasterRepository tagMasterRepository;

  private final TeamLookupPort teamLookup;
  private final ProcessInstanceCounterPort counters;
  private final ProcessInstanceBulkActionPort bulkActions;
  private final ProcessDefinitionAuditPort audit;
  private final BackgroundJobPort backgroundJobs;

  private final ClockPort clock;

  // ============================================================
  // 1. SUSPEND
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse suspend(
      UUID processDefinitionId, SuspendProcessDefinitionRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    // HTTP concern: reason length phụ thuộc vào suspendRunningInstances
    int minReasonLength = Boolean.TRUE.equals(request.suspendRunningInstances()) ? 15 : 10;
    validateReason(request.reason(), minReasonLength);

    // Cross-aggregate: tùy chọn suspend running instances
    if (Boolean.TRUE.equals(request.suspendRunningInstances())) {
      bulkActions.requestSuspendRunningInstances(processDefinitionId, request.reason(), actorId);
    }

    entity.suspend(); // entity tự throw nếu đã SUSPENDED / ARCHIVED
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    audit.suspended(actorId, saved.getId(), request.reason());

    return buildDetail(saved);
  }

  // ============================================================
  // 2. ACTIVATE
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse activate(
      UUID processDefinitionId, ActivateProcessDefinitionRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    entity.activate(); // entity tự throw nếu đã ACTIVE / ARCHIVED
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    audit.activated(actorId, saved.getId(), request.reason());

    return buildDetail(saved);
  }

  // ============================================================
  // 3. ARCHIVE
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse archive(
      UUID processDefinitionId, ArchiveProcessDefinitionRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    // HTTP concern: reason min-length phụ thuộc force flag
    int minReasonLength = request.force() ? 20 : 10;
    validateReason(request.reason(), minReasonLength);

    // Cross-aggregate: check + force terminate running instances
    long runningCount = counters.countRunningByDefinitionId(processDefinitionId);
    if (runningCount > 0) {
      if (!request.force()) {
        throw BusinessException.of(
            ErrorCode.INSTANCE_STILL_RUNNING,
            "Cannot archive process definition because it still has active instances. "
                + "Complete or terminate them first, or use force archive "
                + "with administrator privileges.");
      }
      bulkActions.requestArchiveTermination(processDefinitionId, request.reason(), actorId);
    }

    entity.archive(actorId, request.reason(), clock.now());
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    audit.archived(actorId, saved.getId(), request.reason());

    return buildDetail(saved);
  }

  // ============================================================
  // 4. UNARCHIVE
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse unarchive(
      UUID processDefinitionId, UnarchiveProcessDefinitionRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    // HTTP concern: reason min-length
    validateReason(request.reason(), 20);

    // Application concern: grace period (cần clock)
    if (entity.getArchivedAt() != null) {
      long daysArchived = Duration.between(entity.getArchivedAt(), clock.now()).toDays();
      if (daysArchived > UNARCHIVE_GRACE_PERIOD_DAYS) {
        throw BusinessException.of(
            ErrorCode.UNARCHIVE_GRACE_PERIOD_EXCEEDED,
            "Process definition has exceeded the "
                + UNARCHIVE_GRACE_PERIOD_DAYS
                + "-day unarchive grace period.");
      }
    }

    entity.unarchive(); // entity tự throw nếu không ARCHIVED
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    audit.unarchived(actorId, saved.getId(), request.reason());

    return buildDetail(saved);
  }

  // ============================================================
  // 5. CHANGE OWNER
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse changeOwner(
      UUID processDefinitionId, ChangeOwnerRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    // Cross-aggregate: team tồn tại
    if (request.ownerTeamId() == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Owner team is required");
    }
    if (!teamLookup.exists(request.ownerTeamId())) {
      throw BusinessException.of(ErrorCode.TEAM_NOT_FOUND, "Owner team not found");
    }

    entity.changeOwner(request.ownerTeamId());
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    audit.ownerChanged(actorId, saved.getId(), request.ownerTeamId());

    return buildDetail(saved);
  }

  // ============================================================
  // 6. UPDATE METADATA
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse updateMetadata(
      UUID processDefinitionId, UpdateMetadataRequest request, UUID actorId) {

    ProcessDefinitionEntity entity = loadOrThrow(processDefinitionId);

    List<String> nextTags = request.tags() == null ? List.of() : request.tags();
    if (nextTags.size() > MAX_TAGS_COUNT) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Too many tags (max " + MAX_TAGS_COUNT + ")");
    }

    entity.updateMetadata(request.description());
    ProcessDefinitionEntity saved = processDefinitionRepository.save(entity);

    replaceTags(saved.getId(), nextTags);

    audit.metadataUpdated(actorId, saved.getId());

    return buildDetail(saved);
  }

  // ============================================================
  // 7. MIGRATE
  // ============================================================

  @Override
  public MigrationRequestResponse migrate(
      UUID processDefinitionId, MigrateProcessDefinitionRequest request, UUID actorId) {

    // HTTP concern: confirm checkbox
    if (!request.confirmed()) {
      throw BusinessException.of(
          ErrorCode.CONFIRMATION_REQUIRED, "Migration confirmation is required");
    }

    UUID jobId =
        backgroundJobs.enqueueMigration(
            processDefinitionId, request.targetVersion(), request.reason(), actorId);
    audit.migrationRequested(actorId, processDefinitionId, request.targetVersion());

    return new MigrationRequestResponse(jobId, "queued");
  }

  // ============================================================
  // PRIVATE — LOAD
  // ============================================================

  private ProcessDefinitionEntity loadOrThrow(UUID processDefinitionId) {
    return processDefinitionRepository
        .findById(processDefinitionId)
        .orElseThrow(
            () ->
                BusinessException.of(
                    ErrorCode.PROCESS_NOT_FOUND,
                    "Process definition not found with ID: " + processDefinitionId));
  }

  // ============================================================
  // PRIVATE — REASON VALIDATION
  // ============================================================

  private void validateReason(String reason, int minLength) {
    if (reason == null || reason.trim().length() < minLength) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR, "Reason must be at least " + minLength + " characters long.");
    }
  }

  // ============================================================
  // PRIVATE — TAG MANAGEMENT
  // ============================================================

  private void replaceTags(UUID processDefinitionId, List<String> tagNames) {
    processTagRepository.deleteByProcessDefinitionId(processDefinitionId);
    for (String name : tagNames) {
      TagMasterEntity master =
          tagMasterRepository
              .findByName(name)
              .orElseGet(() -> tagMasterRepository.save(TagMasterEntity.create(name)));
      processTagRepository.save(ProcessTagEntity.create(processDefinitionId, master.getId()));
    }
  }

  private List<String> findTagNames(UUID processDefinitionId) {
    return processTagRepository.findByProcessDefinitionId(processDefinitionId).stream()
        .map(ProcessTagEntity::getTagMasterId)
        .map(tagMasterRepository::findById)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .map(TagMasterEntity::getName)
        .toList();
  }

  // ============================================================
  // PRIVATE — BUILD DETAIL
  // ============================================================

  private ProcessDefinitionDetailResponse buildDetail(ProcessDefinitionEntity entity) {
    UUID id = entity.getId();

    String ownerTeamName =
        entity.getOwnerTeamId() == null ? null : teamLookup.displayName(entity.getOwnerTeamId());

    List<String> tags = findTagNames(id);

    List<ProcessDefinitionVersionSummaryResponse> versions =
        versionRepository.findByProcessDefinitionIdOrderByVersionNumberDesc(id).stream()
            .map(v -> ProcessDefinitionMapper.toVersionSummary(v, null))
            .toList();

    var stats =
        new ProcessDefinitionDetailResponse.ProcessInstanceStats(
            counters.countRunningByDefinitionId(id),
            counters.countSuspendedByDefinitionId(id),
            counters.countOpenIncidentsByDefinitionId(id),
            counters.countCompletedByDefinitionId(id));

    return ProcessDefinitionMapper.toDetail(entity, ownerTeamName, tags, versions, stats);
  }
}
