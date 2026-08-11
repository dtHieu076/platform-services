package com.reportplatform.core.template.interfaces.rest;
import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.SecurityRole;
import com.reportplatform.core.security.tenant.AdminTenantScopeResolver;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.CatalogPageResponse;
import com.reportplatform.core.template.application.command.ChangeTemplateStatusCommand;
import com.reportplatform.core.template.application.command.DeleteTemplateCommand;
import com.reportplatform.core.template.application.command.PublishTemplateVersionCommand;
import com.reportplatform.core.template.application.command.TestRenderTemplateVersionCommand;
import com.reportplatform.core.template.application.port.in.ChangeTemplateStatusUseCase;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;
import com.reportplatform.core.template.application.port.in.DownloadTemplateUseCase;
import com.reportplatform.core.template.application.port.in.GetTemplateUseCase;
import com.reportplatform.core.template.application.port.in.ListTemplatesUseCase;
import com.reportplatform.core.template.application.port.in.PublishTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.in.TestRenderTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.query.DownloadTemplateQuery;
import com.reportplatform.core.template.application.query.GetTemplateQuery;
import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateContentView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.application.view.TestRenderResultView;
import com.reportplatform.core.template.domain.exception.InvalidJrxmlException;
import com.reportplatform.core.template.domain.model.TemplateStatus;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateSummaryResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.interfaces.rest.dto.request.ChangeTemplateStatusRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.PublishTemplateVersionRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.TestRenderRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.UpdateTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.UploadTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateResponse;
import com.reportplatform.core.template.interfaces.rest.mapper.TemplateRestMapper;
import java.io.IOException;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
/**
 * §6 R6 — PACKAGE-PRIVATE.
 *
 * <p>US-007 S7: các endpoint GHI yêu cầu @RequireRole(OPERATOR) (RoleCheckAspect -> 403 nếu thiếu).
 * Tenant scope: OPERATOR (tenant-scoped admin/operator) dùng tenantId trong principal; SUPER_ADMIN dùng X-Tenant-Id.
 */
@RestController
@RequestMapping("/api/v1/admin/templates")
class TemplateAdminController {
    private final UploadTemplateUseCase uploadTemplateUseCase;
    private final PublishTemplateVersionUseCase publishTemplateVersionUseCase;
    private final TestRenderTemplateVersionUseCase testRenderTemplateVersionUseCase;
    private final UpdateTemplateMetadataUseCase updateMetadataUseCase;
    private final ChangeTemplateStatusUseCase changeTemplateStatusUseCase;
    private final DeleteTemplateUseCase deleteTemplateUseCase;
    private final GetTemplateUseCase getTemplateUseCase;
    private final DownloadTemplateUseCase downloadTemplateUseCase;
    private final ListTemplatesUseCase listTemplatesUseCase;
    private final AdminTenantScopeResolver tenantScopeResolver;
    TemplateAdminController(UploadTemplateUseCase uploadTemplateUseCase,
                            PublishTemplateVersionUseCase publishTemplateVersionUseCase,
                            TestRenderTemplateVersionUseCase testRenderTemplateVersionUseCase,
                            UpdateTemplateMetadataUseCase updateMetadataUseCase,
                            ChangeTemplateStatusUseCase changeTemplateStatusUseCase,
                            DeleteTemplateUseCase deleteTemplateUseCase,
                            GetTemplateUseCase getTemplateUseCase,
                            DownloadTemplateUseCase downloadTemplateUseCase,
                            ListTemplatesUseCase listTemplatesUseCase,
                            AdminTenantScopeResolver tenantScopeResolver) {
        this.uploadTemplateUseCase = uploadTemplateUseCase;
        this.publishTemplateVersionUseCase = publishTemplateVersionUseCase;
        this.testRenderTemplateVersionUseCase = testRenderTemplateVersionUseCase;
        this.updateMetadataUseCase = updateMetadataUseCase;
        this.changeTemplateStatusUseCase = changeTemplateStatusUseCase;
        this.deleteTemplateUseCase = deleteTemplateUseCase;
        this.getTemplateUseCase = getTemplateUseCase;
        this.downloadTemplateUseCase = downloadTemplateUseCase;
        this.listTemplatesUseCase = listTemplatesUseCase;
        this.tenantScopeResolver = Objects.requireNonNull(tenantScopeResolver);
    }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<ApiResponse<TemplateResponse>> upload(
            @Valid @RequestPart("metadata") UploadTemplateMetadataRequest metadata,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "force", defaultValue = "false") boolean force) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".jrxml")) {
            throw new InvalidJrxmlException("Chỉ chấp nhận file .jrxml");
        }
        TemplateView v = uploadTemplateUseCase.execute(
                TemplateRestMapper.toCommand(metadata, file.getBytes(), force));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }
    /** US-008: test render với data mẫu -> preview inline (không lưu). */
    @PostMapping("/{id}/versions/{versionId}/test-render")
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<byte[]> testRender(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @Valid @RequestBody TestRenderRequest req) {
        TestRenderResultView v = testRenderTemplateVersionUseCase.execute(
                new TestRenderTemplateVersionCommand(id, versionId, req.sampleDataJson(), req.outputFormat()));
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, v.contentType());
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline");
        return new ResponseEntity<>(v.content(), headers, HttpStatus.OK);
    }
    /** US-009: publish version + complexity/subReportCount (+force xác nhận nếu chưa test render). */
    @PostMapping("/{id}/versions/{versionId}/publish")
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<ApiResponse<TemplateResponse>> publishVersion(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @Valid @RequestBody PublishTemplateVersionRequest req) {
        TemplateView v = publishTemplateVersionUseCase.execute(
                new PublishTemplateVersionCommand(id, versionId, req.complexity(),
                        req.subReportCount(), req.force()));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }
    @PutMapping("/{id}")
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<ApiResponse<TemplateResponse>> updateMetadata(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTemplateMetadataRequest req) {
        TemplateView v = updateMetadataUseCase.execute(TemplateRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }
    @PatchMapping("/{id}/status")
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<ApiResponse<TemplateResponse>> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeTemplateStatusRequest req) {
        TemplateView v = changeTemplateStatusUseCase.execute(
                new ChangeTemplateStatusCommand(id, req.status()));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }
    @DeleteMapping("/{id}")
    @RequireRole(SecurityRole.OPERATOR)   // US-007 S7
    ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        deleteTemplateUseCase.execute(new DeleteTemplateCommand(id));
        return ResponseEntity.ok(ApiResponse.ok());
    }
    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<TemplateResponse>> get(
            @PathVariable UUID id,
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        TemplateView v = getTemplateUseCase.execute(new GetTemplateQuery(tenantId, id));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }
    @GetMapping("/{id}/versions/{versionId}/content")
    ResponseEntity<byte[]> download(
            @PathVariable UUID id,
            @PathVariable UUID versionId,
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        TemplateContentView v = downloadTemplateUseCase.execute(
                new DownloadTemplateQuery(tenantId, id, versionId));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + v.templateCode() + ".jrxml\"");
        headers.set("X-Template-Checksum", v.checksum());
        return new ResponseEntity<>(v.content(), headers, HttpStatus.OK);
    }
    @GetMapping
    ResponseEntity<ApiResponse<CatalogPageResponse<TemplateSummaryResponse>>> list(
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String templateCode,
            @RequestParam(required = false) TemplateStatus status,
            @RequestParam(required = false) OutputFormat outputFormat,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        PageView<TemplateSummaryView> paged = listTemplatesUseCase.execute(
                new ListTemplatesQuery(tenantId, keyword, templateCode, status, outputFormat, page, pageSize));
        List<TemplateSummaryResponse> items = paged.items().stream()
                .map(TemplateRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                CatalogPageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems(),
                        "Chưa có report template nào trong tenant hiện tại. Hãy upload template .jrxml mới.")));
    }
}
