package com.reportplatform.core.template;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.template.dto.TemplateParameterDto;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @PostMapping
    @Operation(summary = "Táº£i lÃªn template JasperReports (.jrxml)")
    public ResponseEntity<ApiResponse<TemplateResponse>> uploadTemplate(
            @RequestParam("tenantId") UUID tenantId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "outputFormatsSupported", required = false) String[] outputFormatsSupported) {
        TemplateResponse response = templateService.uploadTemplate(tenantId, file, outputFormatsSupported);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/test-render")
    @Operation(summary = "Kiá»ƒm tra render template vá»›i dá»¯ liá»‡u máº«u")
    public ResponseEntity<ApiResponse<TestRenderResponse>> testRender(
            @PathVariable UUID id,
            @Valid @RequestBody TestRenderRequest request) {
        TestRenderResponse response = templateService.testRender(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Láº¥y danh sÃ¡ch cÃ¡c template")
    public ResponseEntity<ApiResponse<List<TemplateResponse>>> getAllTemplates() {
        List<TemplateResponse> response = templateService.getAllTemplates();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/parameters")
    @Operation(summary = "Trích xuất danh sách tham số nghiệp vụ trực tiếp từ tệp tin JRXML")
    public ResponseEntity<ApiResponse<List<TemplateParameterDto>>> getTemplateParameters(
            @PathVariable UUID id) {
        List<TemplateParameterDto> response = templateService.getTemplateParameters(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
