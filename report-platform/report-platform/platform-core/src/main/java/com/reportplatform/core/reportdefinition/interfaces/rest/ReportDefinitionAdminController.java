package com.reportplatform.core.reportdefinition.interfaces.rest;
import com.reportplatform.core.reportdefinition.application.command.ArchiveVersionCommand;
import com.reportplatform.core.reportdefinition.application.command.ChangeDefinitionStatusCommand;
import com.reportplatform.core.reportdefinition.application.command.DeprecateFieldCommand;
import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.AddVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ArchiveVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ChangeDefinitionStatusUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.CreateReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.DeprecateFieldUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.GetVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.ListReportDefinitionsUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.PublishVersionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.RenameReportDefinitionUseCase;
import com.reportplatform.core.reportdefinition.application.port.in.UpdateDraftVersionUseCase;
import com.reportplatform.core.reportdefinition.application.query.GetReportDefinitionQuery;
import com.reportplatform.core.reportdefinition.application.query.GetVersionQuery;
import com.reportplatform.core.reportdefinition.application.query.ListReportDefinitionsQuery;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.tenant.AdminTenantScopeResolver;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.CatalogPageResponse;
import com.reportplatform.core.reportdefinition.application.view.PageView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.AddVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.ChangeDefinitionStatusRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.RenameReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.UpdateDraftVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionSummaryResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.VersionResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.mapper.ReportDefinitionRestMapper;
import java.util.Objects;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
@RestController
@RequestMapping("/api/v1/admin/report-definitions")
class ReportDefinitionAdminController {
    private final CreateReportDefinitionUseCase createUseCase;
    private final AddVersionUseCase addVersionUseCase;
    private final PublishVersionUseCase publishVersionUseCase;
    private final ArchiveVersionUseCase archiveVersionUseCase;
    private final UpdateDraftVersionUseCase updateDraftVersionUseCase;
    private final RenameReportDefinitionUseCase renameUseCase;
    private final ChangeDefinitionStatusUseCase changeStatusUseCase;
    private final DeprecateFieldUseCase deprecateFieldUseCase;
    private final GetReportDefinitionUseCase getUseCase;
    private final GetVersionUseCase getVersionUseCase;
    private final ListReportDefinitionsUseCase listUseCase;
    private final AdminTenantScopeResolver tenantScopeResolver;
    ReportDefinitionAdminController(CreateReportDefinitionUseCase createUseCase,
                                    AddVersionUseCase addVersionUseCase,
                                    PublishVersionUseCase publishVersionUseCase,
                                    ArchiveVersionUseCase archiveVersionUseCase,
                                    UpdateDraftVersionUseCase updateDraftVersionUseCase,
                                    RenameReportDefinitionUseCase renameUseCase,
                                    ChangeDefinitionStatusUseCase changeStatusUseCase,
                                    DeprecateFieldUseCase deprecateFieldUseCase,
                                    GetReportDefinitionUseCase getUseCase,
                                    GetVersionUseCase getVersionUseCase,
                                    ListReportDefinitionsUseCase listUseCase,
                                    AdminTenantScopeResolver tenantScopeResolver) {
        this.createUseCase = createUseCase;
        this.addVersionUseCase = addVersionUseCase;
        this.publishVersionUseCase = publishVersionUseCase;
        this.archiveVersionUseCase = archiveVersionUseCase;
        this.updateDraftVersionUseCase = updateDraftVersionUseCase;
        this.renameUseCase = renameUseCase;
        this.changeStatusUseCase = changeStatusUseCase;
        this.deprecateFieldUseCase = deprecateFieldUseCase;
        this.getUseCase = getUseCase;
        this.getVersionUseCase = getVersionUseCase;
        this.listUseCase = listUseCase;
        this.tenantScopeResolver = Objects.requireNonNull(tenantScopeResolver);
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
    @PatchMapping("/{id}/status")
    ResponseEntity<ApiResponse<ReportDefinitionResponse>> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeDefinitionStatusRequest req) {
        ReportDefinitionView v = changeStatusUseCase.execute(
                new ChangeDefinitionStatusCommand(id, req.status()));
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
    /** US-012 S3: đánh dấu 1 field deprecated trên DRAFT version. */
    @PostMapping("/{id}/versions/{versionId}/fields/{fieldName}/deprecate")
    ResponseEntity<ApiResponse<VersionResponse>> deprecateField(
            @PathVariable UUID id, @PathVariable UUID versionId, @PathVariable String fieldName) {
        VersionView v = deprecateFieldUseCase.execute(
                new DeprecateFieldCommand(id, versionId, fieldName));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }
    /** US-042 S3: confirmExtraFields=true để xác nhận publish khi schema còn field thừa (soft mode). */
    @PostMapping("/{id}/versions/{versionId}/publish")
    ResponseEntity<ApiResponse<VersionResponse>> publish(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @RequestParam(name = "confirmExtraFields", defaultValue = "false") boolean confirmExtraFields) {
        VersionView v = publishVersionUseCase.execute(
                new PublishVersionCommand(id, versionId, confirmExtraFields));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }
    @PostMapping("/{id}/versions/{versionId}/archive")
    ResponseEntity<ApiResponse<VersionResponse>> archive(
            @PathVariable UUID id, @PathVariable UUID versionId) {
        VersionView v = archiveVersionUseCase.execute(new ArchiveVersionCommand(id, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }
    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<ReportDefinitionResponse>> get(
            @PathVariable UUID id,
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        ReportDefinitionView v = getUseCase.execute(new GetReportDefinitionQuery(tenantId, id));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }
    @GetMapping("/{id}/versions/{versionId}")
    ResponseEntity<ApiResponse<VersionResponse>> getVersion(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        VersionView v = getVersionUseCase.execute(new GetVersionQuery(tenantId, id, versionId));
        return ResponseEntity.ok(ApiResponse.ok(ReportDefinitionRestMapper.toResponse(v)));
    }
    @GetMapping
    ResponseEntity<ApiResponse<CatalogPageResponse<ReportDefinitionSummaryResponse>>> list(
            @RequestHeader(name = "X-Tenant-Id", required = false) UUID tenantOverride,
            @AuthenticationPrincipal AuthenticatedAdmin admin,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String reportCode,
            @RequestParam(required = false) DefinitionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        UUID tenantId = tenantScopeResolver.resolve(admin, tenantOverride);
        PageView<ReportDefinitionSummaryView> paged = listUseCase.execute(
                new ListReportDefinitionsQuery(tenantId, keyword, reportCode, status, page, pageSize));
        List<ReportDefinitionSummaryResponse> items = paged.items().stream()
                .map(ReportDefinitionRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                CatalogPageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems(),
                        "Chưa có report definition nào trong tenant hiện tại. Hãy tạo report definition mới.")));
    }
}
