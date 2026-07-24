package com.workflowplatform.core.integration;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.integration.dto.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IntegrationService {

        ServiceResponse register(String environment, RegisterServiceRequest request);

        CredentialResponse issueCredential(String environment, UUID serviceId, IssueCredentialRequest request);

        Map<String, Object> updateTopicPermissions(String environment, UUID serviceId,
                        UpdateTopicPermissionsRequest request);

        PageResponse<ServiceResponse> list(String environment, Integer page, Integer pageSize, String status,
                        UUID ownerTeamId);

        ServiceDetailResponse getById(String environment, UUID id, Instant statsFrom, Instant statsTo);

        ServiceResponse update(String environment, UUID id, UpdateServiceRequest request);

        HealthCheckResponse healthCheck(String environment, UUID id);

        Map<String, Object> updateProcessPermissions(String environment, UUID serviceId,
                        UpdateProcessPermissionsRequest request);

        // --- CÁC HÀM THÊM MỚI ĐỂ HOÀN THIỆN EPIC ---

        void unregisterService(String environment, UUID id);

        void revokeCredential(String environment, UUID id, UUID credId);

        ServiceResponse suspendService(String environment, UUID id, String reason);

        ServiceResponse activateService(String environment, UUID id);

        /**
         * SÓNG 2: Lookup phẳng trả về danh sách các dịch vụ vệ tinh đang hoạt động
         * (không phân trang),
         * tự động giới hạn và bọc kiểm tra quyền sở hữu Team Scope.
         */
        List<ServiceLookupResponse> lookupActiveServices(String environment);
}