package com.workflowplatform.core.processdefinition.mapper;

import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionLookupResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionSummaryResponse;
import com.workflowplatform.core.processdefinition.dto.response.TagMasterResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.entity.TagMasterEntity;
import com.workflowplatform.core.processdefinition.integration.BpmnQualityCheckPort;
import java.util.List;

public final class ProcessDefinitionMapper {

  private ProcessDefinitionMapper() {}

  // ============================================================
  // LIST / DETAIL
  // ============================================================

  public static ProcessDefinitionResponse toListItem(
      ProcessDefinitionEntity entity,
      String ownerTeamName,
      List<String> tags,
      long runningInstanceCount,
      long openIncidentCount) {

    if (entity == null) {
      return null;
    }
    return new ProcessDefinitionResponse(
        entity.getId(),
        entity.getBpmnProcessId(),
        entity.getName(),
        entity.getDescription(),
        entity.getStatus(),
        entity.getLatestVersion(),
        entity.getOwnerTeamId(),
        ownerTeamName,
        tags,
        runningInstanceCount,
        openIncidentCount,
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }

  public static ProcessDefinitionDetailResponse toDetail(
      ProcessDefinitionEntity entity,
      String ownerTeamName,
      List<String> tags,
      List<ProcessDefinitionVersionSummaryResponse> versions,
      ProcessDefinitionDetailResponse.ProcessInstanceStats instanceStats) {
    return toDetail(entity, ownerTeamName, tags, versions, instanceStats, List.of());
  }

  public static ProcessDefinitionDetailResponse toDetail(
      ProcessDefinitionEntity entity,
      String ownerTeamName,
      List<String> tags,
      List<ProcessDefinitionVersionSummaryResponse> versions,
      ProcessDefinitionDetailResponse.ProcessInstanceStats instanceStats,
      List<BpmnQualityCheckPort.QualityWarning> designWarnings) {
    if (entity == null) return null;
    return new ProcessDefinitionDetailResponse(
        entity.getId(),
        entity.getBpmnProcessId(),
        entity.getName(),
        entity.getDescription(),
        entity.getStatus(),
        entity.getLatestVersion(),
        entity.getOwnerTeamId(),
        ownerTeamName,
        tags,
        instanceStats,
        versions,
        entity.getCreatedAt(),
        entity.getUpdatedAt(),
        entity.getArchivedAt(),
        entity.getArchivedReason(),
        designWarnings);
  }

  // ============================================================
  // VERSION
  // ============================================================

  public static ProcessDefinitionVersionResponse toVersion(
      ProcessDefinitionVersionEntity entity, String deployedByName) {

    if (entity == null) {
      return null;
    }
    return new ProcessDefinitionVersionResponse(
        entity.getVersionNumber(),
        entity.getZeebeDeploymentKey(),
        entity.getZeebeProcessDefinitionKey(),
        entity.getDeploySource(),
        entity.getDeployedBy(),
        deployedByName,
        entity.getDeployedAt(),
        entity.getChangeSummary(),
        entity.getBpmnContent());
  }

  public static ProcessDefinitionVersionSummaryResponse toVersionSummary(
      ProcessDefinitionVersionEntity entity, String deployedByName) {

    if (entity == null) {
      return null;
    }
    return new ProcessDefinitionVersionSummaryResponse(
        entity.getVersionNumber(),
        entity.getZeebeDeploymentKey(),
        entity.getZeebeProcessDefinitionKey(),
        entity.getDeploySource(),
        entity.getDeployedBy(),
        deployedByName,
        entity.getDeployedAt(),
        entity.getChangeSummary());
  }

  // ============================================================
  // LOOKUP
  // ============================================================

  public static ProcessDefinitionLookupResponse toLookup(
      ProcessDefinitionEntity entity, String ownerTeamName) {

    if (entity == null) {
      return null;
    }
    return new ProcessDefinitionLookupResponse(
        entity.getId(),
        entity.getBpmnProcessId(),
        entity.getName(),
        entity.getLatestVersion(),
        ownerTeamName);
  }

  // ============================================================
  // TAG MASTER
  // ============================================================

  public static TagMasterResponse toTagMaster(TagMasterEntity entity) {
    if (entity == null) {
      return null;
    }
    return new TagMasterResponse(entity.getId(), entity.getName());
  }
}
