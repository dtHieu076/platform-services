package com.reportplatform.core.reportdefinition.controller;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.service.ReportDefinitionService;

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
    @Operation(summary = "Táº¡o Ä‘á»‹nh nghÄ©a bÃ¡o cÃ¡o má»›i vá»›i báº£n nhÃ¡p Ä‘áº§u tiÃªn")
    public ResponseEntity<ApiResponse<ReportDefinitionResponse>> createReportDefinition(
            @Valid @RequestBody CreateReportDefinitionRequest request) {
        ReportDefinitionResponse response = reportDefinitionService.createReportDefinition(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/versions/{versionId}/publish")
    @Operation(summary = "Xuáº¥t báº£n báº£n nhÃ¡p cá»§a Ä‘á»‹nh nghÄ©a bÃ¡o cÃ¡o")
    public ResponseEntity<ApiResponse<PublishVersionResponse>> publishVersion(
            @PathVariable UUID id,
            @PathVariable UUID versionId) {
        PublishVersionResponse response = reportDefinitionService.publishVersion(id, versionId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Láº¥y danh sÃ¡ch cÃ¡c Ä‘á»‹nh nghÄ©a bÃ¡o cÃ¡o")
    public ResponseEntity<ApiResponse<List<ReportDefinitionResponse>>> getAllReportDefinitions() {
        List<ReportDefinitionResponse> response = reportDefinitionService.getAllReportDefinitions();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
