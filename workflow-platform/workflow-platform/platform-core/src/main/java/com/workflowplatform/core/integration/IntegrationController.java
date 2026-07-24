package com.workflowplatform.core.integration;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.integration.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
@Tag(name = "Integration", description = "Phân hệ quản trị vòng đời và phân quyền kết nối Microservices vệ tinh")
public class IntegrationController {

    private final IntegrationService integrationService;

    @Operation(summary = "Đăng ký một service vệ tinh mới", description = "US-026: Tạo mới cấu hình service ở trạng thái inactive")
    @PostMapping
    @PreAuthorize("hasRole('ROLE_PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<ServiceResponse>> register(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterServiceRequest request) {
        ServiceResponse response = integrationService.register(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Cấp một API Key bảo mật", description = "US-027: Sinh cặp Client ID và Secret thô, chỉ hiển thị một lần duy nhất")
    @PostMapping("/{id}/credentials")
    @PreAuthorize("hasRole('ROLE_PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<CredentialResponse>> issueCredential(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody IssueCredentialRequest request) {
        CredentialResponse response = integrationService.issueCredential(environment, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Thu hồi một API Key độc lập", description = "US-027 Scenario 2 & 3: Vô hiệu hóa lập tức một credential mà không cần hủy toàn bộ")
    @DeleteMapping("/{id}/credentials/{credId}")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER')")
    public ResponseEntity<ApiResponse<Void>> revokeCredential(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @PathVariable("credId") UUID credId) {
        integrationService.revokeCredential(environment, id, credId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Cấu hình phân quyền Topic", description = "US-028: Phân quyền các chủ đề (Job Type) service được phép nhận xử lý (cơ chế replace)")
    @PutMapping("/{id}/topic-permissions")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateTopicPermissions(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateTopicPermissionsRequest request) {
        Map<String, Object> response = integrationService.updateTopicPermissions(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Xem danh sách microservices", description = "US-029: Tải danh sách service và thông số liveness connection")
    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR', 'ROLE_VIEWER')")
    public ResponseEntity<PageResponse<ServiceResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "ownerTeamId", required = false) UUID ownerTeamId) {
        PageResponse<ServiceResponse> response = integrationService.list(environment, page, pageSize, status,
                ownerTeamId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Xem thông tin chi tiết một service", description = "US-029: Xem metadata, credentials và hiệu năng xử lý của service")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR', 'ROLE_VIEWER')")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestParam(required = false) Instant statsFrom,
            @RequestParam(required = false) Instant statsTo) {
        ServiceDetailResponse response = integrationService.getById(environment, id, statsFrom, statsTo);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Kiểm tra kết nối chủ động", description = "US-030: Gửi liveness probe (REST Heartbeat check)")
    @PostMapping("/{id}/health-check")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<HealthCheckResponse>> healthCheck(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        HealthCheckResponse response = integrationService.healthCheck(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Cập nhật metadata và giới hạn tải", description = "US-031: Chỉnh sửa hiển thị và giới hạn rate limit (concurrency/throughput)")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER')")
    public ResponseEntity<ApiResponse<ServiceResponse>> update(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateServiceRequest request) {
        ServiceResponse response = integrationService.update(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Tạm ngưng điều phối của service", description = "US-050: Chặn tạm thời yêu cầu fetch job mới của service từ Job Gateway")
    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<ServiceResponse>> suspendService(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestBody Map<String, String> body) {
        String reason = body.get("reason");
        if (reason == null || reason.trim().length() < 10) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Lý do tạm ngưng hoạt động là bắt buộc và phải có độ dài tối thiểu 10 ký tự");
        }
        ServiceResponse response = integrationService.suspendService(environment, id, reason);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Tái kích hoạt hoạt động của service", description = "US-050: Cho phép service kéo việc trở lại bình thường")
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<ServiceResponse>> activateService(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ServiceResponse response = integrationService.activateService(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Hủy đăng ký (xóa mềm) service", description = "US-051: Vô hiệu hóa, dừng webhooks, và đánh dấu xóa mềm service")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> unregisterService(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        integrationService.unregisterService(environment, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Cấu hình quyền khởi chạy Quy trình", description = "Hỗ trợ bảo mật nâng cao cho US-011")
    @PutMapping("/{id}/process-permissions")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateProcessPermissions(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateProcessPermissionsRequest request) {
        Map<String, Object> response = integrationService.updateProcessPermissions(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Lấy danh sách dịch vụ vệ tinh rút gọn để lookup", description = "SÓNG 2 (API 2): Trả về danh sách định danh tĩnh gọn nhẹ làm bộ lọc dropdown")
    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<ServiceLookupResponse>>> lookupActiveServices(
            @RequestHeader("X-Environment") String environment) {
        List<ServiceLookupResponse> lookupList = integrationService.lookupActiveServices(environment);
        return ResponseEntity.ok(ApiResponse.success(lookupList));
    }
}