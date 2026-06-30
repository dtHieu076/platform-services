package com.reportplatform.core.reportdefinition.controller;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionVersionResponse;
import com.reportplatform.core.reportdefinition.service.ReportDefinitionService;
import com.reportplatform.core.reportdefinition.dto.CreateReportVersionRequest;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/report-definitions")
@RequiredArgsConstructor
public class ReportDefinitionController {

    private final ReportDefinitionService reportDefinitionService;

    @PostMapping
    @Operation(summary = "Tạo định nghĩa báo cáo mới")
    public ResponseEntity<ApiResponse<ReportDefinitionResponse>> createReportDefinition(
            @Valid @RequestBody CreateReportDefinitionRequest request) {
        ReportDefinitionResponse response = reportDefinitionService.createReportDefinition(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách các định nghĩa báo cáo")
    public ResponseEntity<ApiResponse<List<ReportDefinitionResponse>>> getAllReportDefinitions() {
        List<ReportDefinitionResponse> response = reportDefinitionService.getAllReportDefinitions();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/versions/{versionId}/publish")
    @Operation(summary = "Xuất bản phiên bản của định nghĩa báo cáo")
    public ResponseEntity<ApiResponse<PublishVersionResponse>> publishVersion(
            @PathVariable("id") UUID id,
            @PathVariable("versionId") UUID versionId) {
        PublishVersionResponse response = reportDefinitionService.publishVersion(id, versionId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "Lấy danh sách tất cả các phiên bản của định nghĩa báo cáo")
    public ResponseEntity<ApiResponse<List<ReportDefinitionVersionResponse>>> getVersions(
            @PathVariable("id") UUID id) {
        List<ReportDefinitionVersionResponse> response = reportDefinitionService.getVersionsByDefinitionId(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/versions")
    @Operation(summary = "Tạo một bản nháp phiên bản mới cho định nghĩa báo cáo sẵn có")
    public ResponseEntity<ApiResponse<ReportDefinitionVersionResponse>> createDraftVersion(
            @PathVariable("id") UUID id,
            @Valid @RequestBody CreateReportVersionRequest request) {
        ReportDefinitionVersionResponse response = reportDefinitionService.createDraftVersion(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }
}