package com.workflow_platform.core.processdefinition;

import com.workflow_platform.core.processdefinition.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.UUID;

public interface ProcessDefinitionService {
    ProcessDefinitionResponse deploy(MultipartFile file, DeployProcessRequest dto);
    List<ProcessDefinitionResponse> list(String status, UUID teamId, String search, List<String> tags, String sortBy, String sortDir, int page, int pageSize);
    ProcessDefinitionResponse getById(UUID id, boolean includeBpmn, boolean includeVersions);
    ProcessDefinitionResponse suspend(UUID id, boolean suspendRunningInstances, String reason);
    ProcessDefinitionResponse activate(UUID id);
    void archive(UUID id, String reason, boolean force);
    ProcessDefinitionResponse changeOwner(UUID id, UUID ownerTeamId);
    BpmnDiffResponse diffVersions(UUID id, int fromVersion, int toVersion);
    BackgroundJobResponse migrate(UUID id, MigrateProcessInstanceRequest request);
    ValidateBpmnResponse validateOnly(MultipartFile file);
    ProcessDefinitionResponse updateMetadata(UUID id, UpdateProcessMetadataRequest request);
}