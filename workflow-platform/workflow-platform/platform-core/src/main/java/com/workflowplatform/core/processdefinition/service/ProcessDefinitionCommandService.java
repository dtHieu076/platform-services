package com.workflowplatform.core.processdefinition.service;

import com.workflowplatform.core.processdefinition.dto.request.ActivateProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ArchiveProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ChangeOwnerRequest;
import com.workflowplatform.core.processdefinition.dto.request.MigrateProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.SuspendProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.UnarchiveProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.UpdateMetadataRequest;
import com.workflowplatform.core.processdefinition.dto.response.MigrationRequestResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import java.util.UUID;

public interface ProcessDefinitionCommandService {

  ProcessDefinitionDetailResponse suspend(
      UUID processDefinitionId, SuspendProcessDefinitionRequest request, UUID actorId);

  ProcessDefinitionDetailResponse activate(
      UUID processDefinitionId, ActivateProcessDefinitionRequest request, UUID actorId);

  ProcessDefinitionDetailResponse archive(
      UUID processDefinitionId, ArchiveProcessDefinitionRequest request, UUID actorId);

  ProcessDefinitionDetailResponse unarchive(
      UUID processDefinitionId, UnarchiveProcessDefinitionRequest request, UUID actorId);

  ProcessDefinitionDetailResponse changeOwner(
      UUID processDefinitionId, ChangeOwnerRequest request, UUID actorId);

  ProcessDefinitionDetailResponse updateMetadata(
      UUID processDefinitionId, UpdateMetadataRequest request, UUID actorId);

  MigrationRequestResponse migrate(
      UUID processDefinitionId, MigrateProcessDefinitionRequest request, UUID actorId);
}
