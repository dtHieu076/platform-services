package com.reportplatform.core.template;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.template.dto.TemplateParameterDto;
import com.reportplatform.core.template.dto.TemplateResponse;
import com.reportplatform.core.template.dto.TestRenderRequest;
import com.reportplatform.core.template.dto.TestRenderResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    @Operation(summary = "Upload JasperReports template (.jrxml)")
    public ResponseEntity<ApiResponse<TemplateResponse>> uploadTemplate(
            @RequestParam("tenantId") UUID tenantId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "outputFormatsSupported", required = false) String[] outputFormatsSupported) {
        TemplateResponse response = templateService.uploadTemplate(tenantId, file, outputFormatsSupported);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/test-render")
    @Operation(summary = "Test template rendering with sample data")
    public ResponseEntity<ApiResponse<TestRenderResponse>> testRender(
            @PathVariable UUID id,
            @Valid @RequestBody TestRenderRequest request) {
        TestRenderResponse response = templateService.testRender(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get a list of templates with pagination and Tenant ID filter")
    public ResponseEntity<ApiResponse<PageResponse<TemplateResponse>>> getAllTemplates(
            @RequestParam(value = "tenantId", required = false) UUID tenantId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<TemplateResponse> templatesPage = templateService.getAllTemplates(tenantId, pageable);

        PageResponse<TemplateResponse> response = PageResponse.<TemplateResponse>builder()
                .items(templatesPage.getContent())
                .page(templatesPage.getNumber())
                .pageSize(templatesPage.getSize())
                .totalItems(templatesPage.getTotalElements())
                .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/parameters")
    @Operation(summary = "Extract business parameter list directly from JRXML file")
    public ResponseEntity<ApiResponse<List<TemplateParameterDto>>> getTemplateParameters(
            @PathVariable UUID id) {
        List<TemplateParameterDto> response = templateService.getTemplateParameters(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete the report template design file by ID")
    public ResponseEntity<ApiResponse<Void>> deleteTemplate(@PathVariable UUID id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.success(null));
    }
}