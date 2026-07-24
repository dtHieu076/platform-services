package com.reportplatform.core.reportdefinition.interfaces.rest;

import com.reportplatform.core.reportdefinition.application.command.ArchiveVersionCommand;
import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AddVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ListReportDefinitionsUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.RenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.query.GetReportDefinitionQuery;
import com.reportplatform.core.reportdefinition.application.query.GetVersionQuery;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.AddVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.RenameReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.UpdateDraftVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionSummaryResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.VersionResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.mapper.ReportDefinitionRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/report-definitions")
class ReportDefinitionAdminController {

    private final CreateReportDefinitionUseCase createUseCase;
    private final AddVersionUseCase addVersionUseCase;
    private final PublishVersionUseCase publishVersionUseCase;
    private final ArchiveVersionUseCase archiveVersionUseCase;
    private final UpdateDraftVersionUseCase updateDraftVersionUseCase;
    private final RenameReportDefinitionUseCase renameUseCase;
    private final GetReportDefinitionUseCase getUseCase;
    private final GetVersionUseCase getVersionUseCase;
    private final ListReportDefinitionsUseCase listUseCase;

    ReportDefinitionAdminController(CreateReportDefinitionUseCase createUseCase,
                                    AddVersionUseCase addVersionUseCase,
                                    PublishVersionUseCase publishVersionUseCase,
                                    ArchiveVersionUseCase archiveVersionUseCase,
                                    UpdateDraftVersionUseCase updateDraftVersionUseCase,
                                    RenameReportDefinitionUseCase renameUseCase,
                                    GetReportDefinitionUseCase getUseCase,
                                    GetVersionUseCase getVersionUseCase,
                                    ListReportDefinitionsUseCase listUseCase) {
        this.createUseCase = createUseCase;
        this.addVersionUseCase = addVersionUseCase;
        this.publishVersionUseCase = publishVersionUseCase;
        this.archiveVersionUseCase = archiveVersionUseCase;
        this.updateDraftVersionUseCase = updateDraftVersionUseCase;
        this.renameUseCase = renameUseCase;
        this.getUseCase = getUseCase;
        this.getVersionUseCase = getVersionUseCase;
        this.listUseCase = listUseCase;
    }

    @PostMapping
    ResponseEntity<ApiResponse<ReportDefinitionResponse>> create(
            @Valid @RequestBody CreateReportDefinitionRequest req) {
        ReportDefinitionView v = createUseCase.execute(ReportDefinitionRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @PutMapping("/{id}")
    ResponseEntity<ApiResponse<ReportDefinitionResponse>> rename(
            @PathVariable UUID id,
            @Valid @RequestBody RenameReportDefinitionRequest req) {
        ReportDefinitionView v = renameUseCase.execute(ReportDefinitionRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/versions")
    ResponseEntity<ApiResponse<VersionResponse>> addVersion(
            @PathVariable UUID id, @Valid @RequestBody AddVersionRequest req) {
        VersionView v = addVersionUseCase.execute(ReportDefinitionRestMapper.toCommand(id, req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @PutMapping("/{id}/versions/{versionId}")
    ResponseEntity<ApiResponse<VersionResponse>> updateDraft(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @Valid @RequestBody UpdateDraftVersionRequest req) {
        VersionView v = updateDraftVersionUseCase.execute(
                ReportDefinitionRestMapper.toCommand(id, versionId, req));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/versions/{versionId}/publish")
    ResponseEntity<ApiResponse<VersionResponse>> publish(
            @PathVariable UUID id, @PathVariable UUID versionId) {
        VersionView v = publishVersionUseCase.execute(new PublishVersionCommand(id, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/versions/{versionId}/archive")
    ResponseEntity<ApiResponse<VersionResponse>> archive(
            @PathVariable UUID id, @PathVariable UUID versionId) {
        VersionView v = archiveVersionUseCase.execute(new ArchiveVersionCommand(id, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<ReportDefinitionResponse>> get(@PathVariable UUID id) {
        ReportDefinitionView v = getUseCase.execute(new GetReportDefinitionQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}/versions/{versionId}")
    ResponseEntity<ApiResponse<VersionResponse>> getVersion(
            @PathVariable UUID id, @PathVariable UUID versionId) {
        VersionView v = getVersionUseCase.execute(new GetVersionQuery(id, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<ReportDefinitionSummaryResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<ReportDefinitionSummaryView> paged = listUseCase.execute(
                new ListReportDefinitionsQuery(tenantId, keyword, page, pageSize));
        List<ReportDefinitionSummaryResponse> items = paged.items().stream()
                .map(ReportDefinitionRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
