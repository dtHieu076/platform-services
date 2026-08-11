package com.reportplatform.core.sharepermission.interfaces.rest;

import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.SecurityRole;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;
import com.reportplatform.core.sharepermission.application.command.RevokeSharePermissionCommand;
import com.reportplatform.core.sharepermission.application.port.in.GetSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.in.GrantSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.in.ListSharePermissionsUseCase;
import com.reportplatform.core.sharepermission.application.port.in.RevokeSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.in.UpdateSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.query.GetSharePermissionQuery;
import com.reportplatform.core.sharepermission.application.query.ListSharePermissionsQuery;
import com.reportplatform.core.sharepermission.application.view.PageView;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.model.PermissionStatus;
import com.reportplatform.core.sharepermission.domain.model.PermissionType;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.request.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.request.UpdateSharePermissionRequest;
import com.reportplatform.core.sharepermission.interfaces.rest.dto.response.SharePermissionResponse;
import com.reportplatform.core.sharepermission.interfaces.rest.mapper.SharePermissionRestMapper;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/share-permissions")
class SharePermissionAdminController {

    private final GrantSharePermissionUseCase grantUseCase;
    private final UpdateSharePermissionUseCase updateUseCase;
    private final RevokeSharePermissionUseCase revokeUseCase;
    private final GetSharePermissionUseCase getUseCase;
    private final ListSharePermissionsUseCase listUseCase;

    SharePermissionAdminController(GrantSharePermissionUseCase grantUseCase,
                                   UpdateSharePermissionUseCase updateUseCase,
                                   RevokeSharePermissionUseCase revokeUseCase,
                                   GetSharePermissionUseCase getUseCase,
                                   ListSharePermissionsUseCase listUseCase) {
        this.grantUseCase = grantUseCase;
        this.updateUseCase = updateUseCase;
        this.revokeUseCase = revokeUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
    }

    @PostMapping
    @RequireRole(SecurityRole.SUPER_ADMIN)   // US-14: cross-tenant nhạy cảm
    ResponseEntity<ApiResponse<SharePermissionResponse>> grant(
            @Valid @RequestBody GrantSharePermissionRequest req) {
        SharePermissionView v = grantUseCase.execute(SharePermissionRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(SharePermissionRestMapper.toResponse(v)));
    }

    @PatchMapping("/{id}")
    @RequireRole(SecurityRole.SUPER_ADMIN)   // US-15
    ResponseEntity<ApiResponse<SharePermissionResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody UpdateSharePermissionRequest req) {
        SharePermissionView v = updateUseCase.execute(SharePermissionRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(SharePermissionRestMapper.toResponse(v)));
    }

    @DeleteMapping("/{id}")
    @RequireRole(SecurityRole.SUPER_ADMIN)   // US-15
    ResponseEntity<ApiResponse<SharePermissionResponse>> revoke(@PathVariable UUID id) {
        SharePermissionView v = revokeUseCase.execute(new RevokeSharePermissionCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(SharePermissionRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<SharePermissionResponse>> get(@PathVariable UUID id) {
        SharePermissionView v = getUseCase.execute(new GetSharePermissionQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(SharePermissionRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<SharePermissionResponse>>> list(
            @RequestParam(required = false) UUID ownerTenantId,
            @RequestParam(required = false) UUID granteeTenantId,
            @RequestParam(required = false) UUID definitionId,
            @RequestParam(required = false) PermissionType permissionType,
            @RequestParam(required = false) PermissionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<SharePermissionView> paged = listUseCase.execute(new ListSharePermissionsQuery(
                ownerTenantId, granteeTenantId, definitionId, permissionType, status, page, pageSize));
        List<SharePermissionResponse> items = paged.items().stream()
                .map(SharePermissionRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
