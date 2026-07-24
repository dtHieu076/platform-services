package com.workflowplatform.core.processdefinition;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.processdefinition.dto.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.UUID;

public interface ProcessDefinitionService {

        ProcessDefinitionResponse deploy(String environment, MultipartFile file,
                        DeployProcessDefinitionRequest request);

        PageResponse<ProcessDefinitionListItemResponse> list(String environment, Integer page, Integer pageSize,
                        String status, UUID teamId, String search, List<String> tags, String sortBy, String sortDir);

        ProcessDefinitionDetailResponse getById(String environment, UUID id, Boolean includeBpmn,
                        Boolean includeVersions);

        ProcessDefinitionVersionResponse getVersion(String environment, UUID id, Integer versionNumber);

        ProcessDefinitionResponse suspend(String environment, UUID id, SuspendProcessDefinitionRequest request);

        ProcessDefinitionResponse activate(String environment, UUID id);

        ProcessDefinitionResponse archive(String environment, UUID id, ArchiveProcessDefinitionRequest request);

        ProcessDefinitionResponse unarchive(String environment, UUID id, UnarchiveProcessDefinitionRequest request);

        ProcessDefinitionResponse changeOwner(String environment, UUID id, ChangeOwnerRequest request);

        VersionDiffResponse diffVersions(String environment, UUID id, Integer fromVersion, Integer toVersion);

        BackgroundJobResponse migrate(String environment, UUID id, MigrateProcessDefinitionRequest request);

        MigratePreflightResponse migratePreflight(String environment, UUID id, MultipartFile bpmnFile,
                        MigratePreflightRequest request);

        ValidateBpmnResponse validate(String environment, MultipartFile file);

        ProcessDefinitionResponse updateMetadata(String environment, UUID id, UpdateMetadataRequest request);

        List<ReferencedTopicResponse> listReferencedTopics(String environment, UUID id);

        /**
         * US-011: Kiểm tra an toàn sự tồn tại của quy trình trong phạm vi được phân
         * quyền.
         * Để tránh rò rỉ thông tin chéo team, nếu quy trình tồn tại nhưng thuộc team
         * khác, hệ thống sẽ trả về false.
         */
        ProcessDefinitionExistsResponse checkExists(String environment, String processKey);

        /**
         * SÓNG 2: Lookup phẳng cho tính năng Autocomplete trên giao diện, không phân
         * trang,
         * tự động lọc dữ liệu theo Team Scope và lưu bộ đệm Redis trong 60 giây.
         */
        List<ProcessDefinitionLookupResponse> lookupActiveDefinitions(String environment);
}