package com.workflowplatform.core.integration.integration.adapter;

import com.workflowplatform.core.integration.dto.response.ServiceProcessReferenceResponse;
import com.workflowplatform.core.integration.integration.ServiceProcessParticipationPort;
import com.workflowplatform.core.integration.integration.TeamLookupPort;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTopicReferenceRepository;
import com.workflowplatform.core.topic.entity.TopicEntity;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Adapter đọc dữ liệu process ↔ topic từ bảng {@code process_topic_references}.
 *
 * <p>Chỉ trả reference thuộc <b>latest version</b> của process đang active (không archived) trong
 * đúng environment.
 */
@Component
@RequiredArgsConstructor
public class ServiceProcessParticipationAdapter implements ServiceProcessParticipationPort {

  private final ProcessTopicReferenceRepository processTopicRefs;
  private final ProcessDefinitionRepository processDefinitions;
  private final ProcessDefinitionVersionRepository versions;
  private final TopicRepository topics;
  private final TeamLookupPort teams;

  // ============================================================
  // findLatestReferences — topic → list process reference
  // ============================================================

  @Override
  public List<ServiceProcessReferenceResponse> findLatestReferences(
      UUID environmentId, Collection<UUID> topicIds) {

    if (environmentId == null || topicIds == null || topicIds.isEmpty()) {
      return List.of();
    }

    // 1. Load tất cả refs của các topic (chỉ lấy refs có topicId trong danh sách)
    List<ProcessTopicReferenceEntity> refs = new ArrayList<>();
    for (UUID topicId : topicIds) {
      refs.addAll(processTopicRefs.findByTopicIdOrderByCreatedAtAsc(topicId));
    }
    if (refs.isEmpty()) {
      return List.of();
    }

    // 2. Batch load version của refs
    Set<UUID> versionIds =
        refs.stream()
            .map(ProcessTopicReferenceEntity::getProcessDefinitionVersionId)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<UUID, ProcessDefinitionVersionEntity> versionById =
        versions.findAllById(versionIds).stream()
            .collect(Collectors.toMap(ProcessDefinitionVersionEntity::getId, Function.identity()));

    // 3. Batch load definition của refs — filter environment + not archived
    Set<UUID> processIds =
        refs.stream()
            .map(ProcessTopicReferenceEntity::getProcessDefinitionId)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<UUID, ProcessDefinitionEntity> defById =
        processDefinitions.findAllById(processIds).stream()
            .filter(d -> environmentId.equals(d.getEnvironmentId()))
            .filter(d -> d.getArchivedAt() == null)
            .collect(Collectors.toMap(ProcessDefinitionEntity::getId, Function.identity()));

    // 4. Batch load topic name
    Map<UUID, String> topicNameById =
        topics.findAllById(topicIds).stream()
            .collect(Collectors.toMap(TopicEntity::getId, TopicEntity::getName, (a, b) -> a));

    // 5. Cache team name để tránh gọi nhiều lần
    Map<UUID, String> teamNameCache = new HashMap<>();

    // 6. Filter + map
    List<ServiceProcessReferenceResponse> result = new ArrayList<>();
    for (ProcessTopicReferenceEntity ref : refs) {
      ProcessDefinitionEntity def = defById.get(ref.getProcessDefinitionId());
      if (def == null) {
        continue;
      }

      ProcessDefinitionVersionEntity version = versionById.get(ref.getProcessDefinitionVersionId());
      if (version == null || version.getVersionNumber() != def.getLatestVersion()) {
        continue;
      }

      result.add(
          new ServiceProcessReferenceResponse(
              def.getId(),
              def.getBpmnProcessId(),
              def.getName(),
              def.getStatus(),
              def.getOwnerTeamId(),
              resolveTeamName(def.getOwnerTeamId(), teamNameCache),
              def.getLatestVersion(),
              ref.getTopicId(),
              topicNameById.get(ref.getTopicId()),
              ref.getElementId(),
              ref.getElementName()));
    }

    return result;
  }

  // ============================================================
  // findAllReferencesForProcesses — process → list topic reference
  // ============================================================

  @Override
  public List<ServiceProcessReferenceResponse> findAllReferencesForProcesses(
      UUID environmentId, Collection<UUID> processDefinitionIds) {

    if (environmentId == null || processDefinitionIds == null || processDefinitionIds.isEmpty()) {
      return List.of();
    }

    // 1. Batch load definitions — filter env + not archived
    Map<UUID, ProcessDefinitionEntity> defById =
        processDefinitions.findAllById(processDefinitionIds).stream()
            .filter(d -> environmentId.equals(d.getEnvironmentId()))
            .filter(d -> d.getArchivedAt() == null)
            .collect(Collectors.toMap(ProcessDefinitionEntity::getId, Function.identity()));

    if (defById.isEmpty()) {
      return List.of();
    }

    // 2. Load latest version của mỗi definition
    Map<UUID, ProcessDefinitionVersionEntity> latestVersionByProcessId = new HashMap<>();
    for (ProcessDefinitionEntity def : defById.values()) {
      versions
          .findByProcessDefinitionIdAndVersionNumber(def.getId(), def.getLatestVersion())
          .ifPresent(v -> latestVersionByProcessId.put(def.getId(), v));
    }

    // 3. Load refs của từng latest version
    List<ProcessTopicReferenceEntity> allRefs = new ArrayList<>();
    for (ProcessDefinitionVersionEntity version : latestVersionByProcessId.values()) {
      allRefs.addAll(
          processTopicRefs.findByProcessDefinitionVersionIdOrderByElementIdAsc(version.getId()));
    }
    if (allRefs.isEmpty()) {
      return List.of();
    }

    // 4. Batch load topic name
    Set<UUID> topicIds =
        allRefs.stream()
            .map(ProcessTopicReferenceEntity::getTopicId)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<UUID, String> topicNameById =
        topics.findAllById(topicIds).stream()
            .collect(Collectors.toMap(TopicEntity::getId, TopicEntity::getName, (a, b) -> a));

    // 5. Cache team name
    Map<UUID, String> teamNameCache = new HashMap<>();

    // 6. Map
    List<ServiceProcessReferenceResponse> result = new ArrayList<>();
    for (ProcessTopicReferenceEntity ref : allRefs) {
      ProcessDefinitionEntity def = defById.get(ref.getProcessDefinitionId());
      if (def == null) {
        continue;
      }

      result.add(
          new ServiceProcessReferenceResponse(
              def.getId(),
              def.getBpmnProcessId(),
              def.getName(),
              def.getStatus(),
              def.getOwnerTeamId(),
              resolveTeamName(def.getOwnerTeamId(), teamNameCache),
              def.getLatestVersion(),
              ref.getTopicId(),
              topicNameById.get(ref.getTopicId()),
              ref.getElementId(),
              ref.getElementName()));
    }

    return result;
  }

  // ============================================================
  // findAllLatestReferencesInEnvironment — all active processes
  // ============================================================

  @Override
  public List<ServiceProcessReferenceResponse> findAllLatestReferencesInEnvironment(
      UUID environmentId) {

    if (environmentId == null) {
      return List.of();
    }

    // 1. Load tất cả process active (không archived) trong env
    List<ProcessDefinitionEntity> activeProcesses =
        processDefinitions.findAll().stream()
            .filter(d -> environmentId.equals(d.getEnvironmentId()))
            .filter(d -> d.getArchivedAt() == null)
            .toList();

    if (activeProcesses.isEmpty()) {
      return List.of();
    }

    // 2. Load latest version của mỗi process
    Map<UUID, ProcessDefinitionVersionEntity> latestVersionByProcessId = new HashMap<>();
    for (ProcessDefinitionEntity def : activeProcesses) {
      versions
          .findByProcessDefinitionIdAndVersionNumber(def.getId(), def.getLatestVersion())
          .ifPresent(v -> latestVersionByProcessId.put(def.getId(), v));
    }

    if (latestVersionByProcessId.isEmpty()) {
      return List.of();
    }

    // 3. Load tất cả topic reference của các latest version
    List<ProcessTopicReferenceEntity> allRefs = new ArrayList<>();
    for (ProcessDefinitionVersionEntity v : latestVersionByProcessId.values()) {
      allRefs.addAll(
          processTopicRefs.findByProcessDefinitionVersionIdOrderByElementIdAsc(v.getId()));
    }

    if (allRefs.isEmpty()) {
      return List.of();
    }

    // 4. Batch load topic name
    Set<UUID> topicIds =
        allRefs.stream()
            .map(ProcessTopicReferenceEntity::getTopicId)
            .collect(Collectors.toCollection(LinkedHashSet::new));

    Map<UUID, String> topicNameById =
        topics.findAllById(topicIds).stream()
            .collect(Collectors.toMap(TopicEntity::getId, TopicEntity::getName, (a, b) -> a));

    // 5. Index definition by id
    Map<UUID, ProcessDefinitionEntity> defById =
        activeProcesses.stream()
            .collect(Collectors.toMap(ProcessDefinitionEntity::getId, Function.identity()));

    // 6. Cache team name
    Map<UUID, String> teamNameCache = new HashMap<>();

    // 7. Map
    List<ServiceProcessReferenceResponse> result = new ArrayList<>();
    for (ProcessTopicReferenceEntity ref : allRefs) {
      ProcessDefinitionEntity def = defById.get(ref.getProcessDefinitionId());
      if (def == null) {
        continue;
      }

      result.add(
          new ServiceProcessReferenceResponse(
              def.getId(),
              def.getBpmnProcessId(),
              def.getName(),
              def.getStatus(),
              def.getOwnerTeamId(),
              resolveTeamName(def.getOwnerTeamId(), teamNameCache),
              def.getLatestVersion(),
              ref.getTopicId(),
              topicNameById.get(ref.getTopicId()),
              ref.getElementId(),
              ref.getElementName()));
    }

    return result;
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private String resolveTeamName(UUID teamId, Map<UUID, String> cache) {
    if (teamId == null) {
      return null;
    }
    return cache.computeIfAbsent(
        teamId,
        id -> teams.findSummary(id).map(TeamLookupPort.TeamSummary::displayName).orElse(null));
  }
}
