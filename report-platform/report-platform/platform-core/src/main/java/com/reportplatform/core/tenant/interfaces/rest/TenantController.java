// platform-core/src/main/java/com/reportplatform/core/tenant/interfaces/rest/TenantController.java
package com.reportplatform.core.tenant.interfaces.rest;
import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.SecurityRole;

import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;
import com.reportplatform.core.tenant.application.command.ArchiveTenantCommand;
import com.reportplatform.core.tenant.application.port.in.ArchiveTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.CreateTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.GetTenantUseCase;
import com.reportplatform.core.tenant.application.port.in.SearchTenantsUseCase;
import com.reportplatform.core.tenant.application.port.in.UpdateTenantStatusUseCase;
import com.reportplatform.core.tenant.application.query.GetTenantQuery;
import com.reportplatform.core.tenant.application.query.SearchTenantsQuery;
import com.reportplatform.core.tenant.application.view.PageView;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.application.view.TenantSummaryView;
import com.reportplatform.core.tenant.domain.model.TenantStatus;
import com.reportplatform.core.tenant.interfaces.rest.dto.request.ArchiveTenantRequest;
import com.reportplatform.core.tenant.interfaces.rest.dto.request.CreateTenantRequest;
import com.reportplatform.core.tenant.interfaces.rest.dto.request.UpdateTenantStatusRequest;
import com.reportplatform.core.tenant.interfaces.rest.dto.response.TenantResponse;
import com.reportplatform.core.tenant.interfaces.rest.dto.response.TenantSummaryResponse;
import com.reportplatform.core.tenant.interfaces.rest.mapper.TenantRestMapper;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE class. Controller mỏng: Request → Command → UseCase →
 * Response.
 */
@RestController
@RequestMapping("/api/v1/admin/tenants")
class TenantController {

    private final CreateTenantUseCase createTenantUseCase;
    private final UpdateTenantStatusUseCase updateTenantStatusUseCase;
    private final ArchiveTenantUseCase archiveTenantUseCase;
    private final GetTenantUseCase getTenantUseCase;
    private final SearchTenantsUseCase searchTenantsUseCase;

    TenantController(CreateTenantUseCase createTenantUseCase,
                     UpdateTenantStatusUseCase updateTenantStatusUseCase,
            ArchiveTenantUseCase archiveTenantUseCase,
                             GetTenantUseCase getTenantUseCase,
                     SearchTenantsUseCase searchTenantsUseCase) {
        this.createTenantUseCase = createTenantUseCase;
        this.updateTenantStatusUseCase = updateTenantStatusUseCase;
        this.archiveTenantUseCase = archiveTenantUseCase;
        this.getTenantUseCase = getTenantUseCase;
        this.searchTenantsUseCase = searchTenantsUseCase;
    }

    @PostMapping
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<TenantResponse>> create(@Valid @RequestBody CreateTenantRequest req) {
        TenantDetailView view = createTenantUseCase.execute(TenantRestMapper.toCommand(req));
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.ok(TenantRestMapper.toResponse(view)));
    }

    @PatchMapping("/{id}/status")
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<TenantResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantStatusRequest req) {
        TenantDetailView view = updateTenantStatusUseCase.execute(TenantRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(TenantRestMapper.toResponse(view)));
    }

    @PostMapping("/{id}/archive")
    @RequireRole(SecurityRole.SUPER_ADMIN)
    ResponseEntity<ApiResponse<TenantResponse>> archive(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ArchiveTenantRequest req) {
        String reason = req == null ? null : req.reason();
        TenantDetailView view = archiveTenantUseCase.execute(
                new ArchiveTenantCommand(id, reason, false));
        return ResponseEntity.ok(ApiResponse.ok(TenantRestMapper.toResponse(view)));
    }

    @PostMapping("/{id}/force-archive")
    ResponseEntity<ApiResponse<TenantResponse>> forceArchive(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ArchiveTenantRequest req) {
        String reason = req == null ? null : req.reason();
        TenantDetailView view = archiveTenantUseCase.execute(
                new ArchiveTenantCommand(id, reason, true));
        return ResponseEntity.ok(ApiResponse.ok(TenantRestMapper.toResponse(view)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<TenantResponse>> get(@PathVariable UUID id) {
        TenantDetailView view = getTenantUseCase.execute(new GetTenantQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(TenantRestMapper.toResponse(view)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<TenantSummaryResponse>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) TenantStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<TenantSummaryView> paged = searchTenantsUseCase.execute(
                new SearchTenantsQuery(keyword, status, page, pageSize));
        List<TenantSummaryResponse> items = paged.items().stream()
                .map(TenantRestMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
