package com.workflowplatform.core.processdefinition.service;

import com.workflowplatform.core.processdefinition.dto.request.ListProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.dto.request.ListTagsMasterRequest;
import com.workflowplatform.core.processdefinition.dto.request.LookupProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.dto.response.MigrationPreflightResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionLookupResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionPageResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionResponse;
import com.workflowplatform.core.processdefinition.dto.response.ReferencedTopicResponse;
import com.workflowplatform.core.processdefinition.dto.response.TagMasterResponse;
import com.workflowplatform.core.processdefinition.dto.response.VersionDiffResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.List;
import java.util.UUID;

public interface ProcessDefinitionQueryService {

  ProcessDefinitionPageResponse list(
      UUID environmentId, ListProcessDefinitionsRequest request, ActorPrincipal actor);

  ProcessDefinitionDetailResponse getById(
      UUID processDefinitionId, UUID environmentId, ActorPrincipal actor);

  ProcessDefinitionVersionResponse getVersion(UUID processDefinitionId, int versionNumber);

  List<ProcessDefinitionLookupResponse> lookup(
      UUID environmentId, ActorPrincipal actor, LookupProcessDefinitionsRequest request);

  List<TagMasterResponse> listTagsMaster(ListTagsMasterRequest request);

  List<ReferencedTopicResponse> listReferencedTopics(UUID processDefinitionId);

  VersionDiffResponse diffVersions(UUID processDefinitionId, int fromVersion, int toVersion);

  MigrationPreflightResponse migratePreflight(UUID processDefinitionId, int targetVersion);
}
