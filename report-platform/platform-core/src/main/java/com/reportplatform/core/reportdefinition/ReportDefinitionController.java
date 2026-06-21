package com.reportplatform.core.reportdefinition;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.reportdefinition.dto.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.dto.PublishVersionResponse;
import com.reportplatform.core.reportdefinition.dto.ReportDefinitionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/report-definitions")
@RequiredArgsConstructor
public class ReportDefinitionController {

    private final ReportDefinitionService reportDefinitionService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReportDefinitionResponse>> createReportDefinition(
            @Valid @RequestBody CreateReportDefinitionRequest request) {
        ReportDefinitionResponse response = reportDefinitionService.createReportDefinition(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/versions/{versionId}/publish")
    public ResponseEntity<ApiResponse<PublishVersionResponse>> publishVersion(
            @PathVariable UUID id,
            @PathVariable UUID versionId) {
        PublishVersionResponse response = reportDefinitionService.publishVersion(id, versionId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
