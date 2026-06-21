package com.reportplatform.core.template;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    @Operation(summary = "Tải lên template JasperReports (.jrxml)")
    public ResponseEntity<ApiResponse<TemplateResponse>> uploadTemplate(
            @RequestParam("tenantId") UUID tenantId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "outputFormatsSupported", required = false) String[] outputFormatsSupported) {
        TemplateResponse response = templateService.uploadTemplate(tenantId, file, outputFormatsSupported);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/test-render")
    @Operation(summary = "Kiểm tra render template với dữ liệu mẫu")
    public ResponseEntity<ApiResponse<TestRenderResponse>> testRender(
            @PathVariable UUID id,
            @Valid @RequestBody TestRenderRequest request) {
        TestRenderResponse response = templateService.testRender(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
