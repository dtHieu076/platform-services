package com.yourplatform.core.processdefinition;

import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.processdefinition.dto.ArchiveProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.ChangeOwnerRequest;
import com.yourplatform.core.processdefinition.dto.DeployProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.MigrateProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionDetailResponse;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionListItemResponse;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionResponse;
import com.yourplatform.core.processdefinition.dto.SuspendProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.UpdateMetadataRequest;
import com.yourplatform.core.processdefinition.dto.ValidateBpmnResponse;
import com.yourplatform.core.processdefinition.dto.VersionDiffResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for Process Definition use cases (UC-01 -> UC-12).
 * Implementation handles BPMN validation, Zeebe DeployResourceCommand dispatch
 * and Platform DB persistence, as described in the API specification.
 */
public interface ProcessDefinitionService {

    // UC-01 / UC-04: deploy a new BPMN file or a new version of an existing process key
    ProcessDefinitionResponse deploy(String environment, MultipartFile file, DeployProcessDefinitionRequest request);

    // UC-02: list process definitions with pagination and filters, scoped to current user's teams
    PageResponse<ProcessDefinitionListItemResponse> list(String environment, Integer page, Integer pageSize,
                                                           String status, UUID teamId, String search,
                                                           List<String> tags, String sortBy, String sortDir);

    // UC-03: get process definition detail, optionally including BPMN content and version history
    ProcessDefinitionDetailResponse getById(String environment, UUID id, Boolean includeBpmn, Boolean includeVersions);

    // UC-05: suspend a process definition (platform-level only, no Zeebe call)
    ProcessDefinitionResponse suspend(String environment, UUID id, SuspendProcessDefinitionRequest request);

    // UC-06: reactivate a suspended process definition
    ProcessDefinitionResponse activate(String environment, UUID id);

    // UC-07: archive a process definition (soft delete)
    ProcessDefinitionResponse archive(String environment, UUID id, ArchiveProcessDefinitionRequest request);

    // UC-08: change the owning team of a process definition
    ProcessDefinitionResponse changeOwner(String environment, UUID id, ChangeOwnerRequest request);

    // UC-09: compute diff between two BPMN versions on-the-fly
    VersionDiffResponse diffVersions(String environment, UUID id, Integer fromVersion, Integer toVersion);

    // UC-10: enqueue an async migration job for running instances
    BackgroundJobResponse migrate(String environment, UUID id, MigrateProcessDefinitionRequest request);

    // UC-11: validate a BPMN file without persisting anything (dry-run)
    ValidateBpmnResponse validate(String environment, MultipartFile file);

    // UC-12: update description and tags of a process definition
    ProcessDefinitionResponse updateMetadata(String environment, UUID id, UpdateMetadataRequest request);
}
