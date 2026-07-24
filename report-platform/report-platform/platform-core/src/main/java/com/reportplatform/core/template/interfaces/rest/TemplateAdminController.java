package com.reportplatform.core.template.interfaces.rest;

import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;
import com.reportplatform.core.template.application.command.DeleteTemplateCommand;
import com.reportplatform.core.template.application.command.ReplaceTemplateContentCommand;
import com.reportplatform.core.template.application.port.in.DeleteTemplateUseCase;
import com.reportplatform.core.template.application.port.in.DownloadTemplateUseCase;
import com.reportplatform.core.template.application.port.in.GetTemplateUseCase;
import com.reportplatform.core.template.application.port.in.ListTemplatesUseCase;
import com.reportplatform.core.template.application.port.in.ReplaceTemplateContentUseCase;
import com.reportplatform.core.template.application.port.in.UpdateTemplateMetadataUseCase;
import com.reportplatform.core.template.application.port.in.UploadTemplateUseCase;
import com.reportplatform.core.template.application.query.DownloadTemplateQuery;
import com.reportplatform.core.template.application.query.GetTemplateQuery;
import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateContentView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.OutputFormat;
import com.reportplatform.core.template.interfaces.rest.dto.request.UpdateTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.UploadTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateResponse;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateSummaryResponse;
import com.reportplatform.core.template.interfaces.rest.mapper.TemplateRestMapper;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 *
 * <p>Endpoints:
 * <ul>
 *   <li>POST   /api/v1/admin/templates            — upload template mới (multipart)</li>
 *   <li>PUT    /api/v1/admin/templates/{id}/content — replace JRXML content (multipart)</li>
 *   <li>PUT    /api/v1/admin/templates/{id}       — update metadata (JSON)</li>
 *   <li>DELETE /api/v1/admin/templates/{id}       — delete</li>
 *   <li>GET    /api/v1/admin/templates/{id}       — get detail</li>
 *   <li>GET    /api/v1/admin/templates/{id}/content — download JRXML</li>
 *   <li>GET    /api/v1/admin/templates            — list (filter + page)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/admin/templates")
class TemplateAdminController {

    private final UploadTemplateUseCase uploadTemplateUseCase;
    private final ReplaceTemplateContentUseCase replaceContentUseCase;
    private final UpdateTemplateMetadataUseCase updateMetadataUseCase;
    private final DeleteTemplateUseCase deleteTemplateUseCase;
    private final GetTemplateUseCase getTemplateUseCase;
    private final DownloadTemplateUseCase downloadTemplateUseCase;
    private final ListTemplatesUseCase listTemplatesUseCase;

    TemplateAdminController(UploadTemplateUseCase uploadTemplateUseCase,
                            ReplaceTemplateContentUseCase replaceContentUseCase,
                            UpdateTemplateMetadataUseCase updateMetadataUseCase,
                            DeleteTemplateUseCase deleteTemplateUseCase,
                            GetTemplateUseCase getTemplateUseCase,
                            DownloadTemplateUseCase downloadTemplateUseCase,
                            ListTemplatesUseCase listTemplatesUseCase) {
        this.uploadTemplateUseCase = uploadTemplateUseCase;
        this.replaceContentUseCase = replaceContentUseCase;
        this.updateMetadataUseCase = updateMetadataUseCase;
        this.deleteTemplateUseCase = deleteTemplateUseCase;
        this.getTemplateUseCase = getTemplateUseCase;
        this.downloadTemplateUseCase = downloadTemplateUseCase;
        this.listTemplatesUseCase = listTemplatesUseCase;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ApiResponse<TemplateResponse>> upload(
            @Valid @RequestPart("metadata") UploadTemplateMetadataRequest metadata,
            @RequestPart("file") MultipartFile file) throws IOException {
        TemplateView v = uploadTemplateUseCase.execute(
                TemplateRestMapper.toCommand(metadata, file.getBytes()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }

    @PutMapping(value = "/{id}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ApiResponse<TemplateResponse>> replaceContent(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file) throws IOException {
        TemplateView v = replaceContentUseCase.execute(
                new ReplaceTemplateContentCommand(id, file.getBytes()));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }

    @PutMapping("/{id}")
    ResponseEntity<ApiResponse<TemplateResponse>> updateMetadata(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTemplateMetadataRequest req) {
        TemplateView v = updateMetadataUseCase.execute(TemplateRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        deleteTemplateUseCase.execute(new DeleteTemplateCommand(id));
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<TemplateResponse>> get(@PathVariable UUID id) {
        TemplateView v = getTemplateUseCase.execute(new GetTemplateQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(TemplateRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}/content")
    ResponseEntity<byte[]> download(@PathVariable UUID id) {
        TemplateContentView v = downloadTemplateUseCase.execute(new DownloadTemplateQuery(id));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + v.templateCode() + ".jrxml\"");
        headers.set("X-Template-Checksum", v.checksum());
        return new ResponseEntity<>(v.content(), headers, HttpStatus.OK);
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<TemplateSummaryResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) OutputFormat outputFormat,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<TemplateSummaryView> paged = listTemplatesUseCase.execute(
                new ListTemplatesQuery(tenantId, keyword, outputFormat, page, pageSize));
        List<TemplateSummaryResponse> items = paged.items().stream()
                .map(TemplateRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
