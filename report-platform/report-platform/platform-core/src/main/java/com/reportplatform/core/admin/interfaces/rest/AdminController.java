package com.reportplatform.core.admin.interfaces.rest;

import com.reportplatform.core.admin.application.port.in.ChangePasswordUseCase;
import com.reportplatform.core.admin.application.port.in.CreateAdminUseCase;
import com.reportplatform.core.admin.application.port.in.GetAdminUseCase;
import com.reportplatform.core.admin.application.port.in.ListAdminsUseCase;
import com.reportplatform.core.admin.application.port.in.UpdateAdminStatusUseCase;
import com.reportplatform.core.admin.application.query.GetAdminQuery;
import com.reportplatform.core.admin.application.query.ListAdminsQuery;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.application.view.PageView;
import com.reportplatform.core.admin.domain.model.AdminStatus;
import com.reportplatform.core.admin.interfaces.rest.dto.request.ChangePasswordRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.request.CreateAdminRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.request.UpdateAdminStatusRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.response.AdminResponse;
import com.reportplatform.core.admin.interfaces.rest.dto.response.AdminSummaryResponse;
import com.reportplatform.core.admin.interfaces.rest.mapper.AdminRestMapper;
import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.SecurityRole;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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

@RestController
@RequestMapping("/api/v1/admin/users")
class AdminController {

    private final CreateAdminUseCase createAdminUseCase;
    private final ChangePasswordUseCase changePasswordUseCase;
    private final UpdateAdminStatusUseCase updateAdminStatusUseCase;
    private final GetAdminUseCase getAdminUseCase;
    private final ListAdminsUseCase listAdminsUseCase;

    AdminController(CreateAdminUseCase createAdminUseCase,
                    ChangePasswordUseCase changePasswordUseCase,
                    UpdateAdminStatusUseCase updateAdminStatusUseCase,
                    GetAdminUseCase getAdminUseCase,
                    ListAdminsUseCase listAdminsUseCase) {
        this.createAdminUseCase = createAdminUseCase;
        this.changePasswordUseCase = changePasswordUseCase;
        this.updateAdminStatusUseCase = updateAdminStatusUseCase;
        this.getAdminUseCase = getAdminUseCase;
        this.listAdminsUseCase = listAdminsUseCase;
    }

    @PostMapping
    @RequireRole(SecurityRole.SUPER_ADMIN)   // G1: chỉ super-admin tạo admin
    ResponseEntity<ApiResponse<AdminResponse>> create(@Valid @RequestBody CreateAdminRequest req) {
        AdminView v = createAdminUseCase.execute(AdminRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(AdminRestMapper.toResponse(v)));
    }

    @PatchMapping("/{id}/password")
    ResponseEntity<ApiResponse<Void>> changePassword(@PathVariable UUID id,
                                                     @Valid @RequestBody ChangePasswordRequest req) {
        changePasswordUseCase.execute(AdminRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @PatchMapping("/{id}/status")
    @RequireRole(SecurityRole.SUPER_ADMIN)   // G1: chỉ super-admin đổi trạng thái admin
    ResponseEntity<ApiResponse<AdminResponse>> updateStatus(@PathVariable UUID id,
                                                            @Valid @RequestBody UpdateAdminStatusRequest req) {
        AdminView v = updateAdminStatusUseCase.execute(AdminRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(AdminRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<AdminResponse>> get(@PathVariable UUID id) {
        AdminView v = getAdminUseCase.execute(new GetAdminQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(AdminRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<AdminSummaryResponse>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) AdminStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<AdminSummaryView> paged = listAdminsUseCase.execute(
                new ListAdminsQuery(keyword, status, page, pageSize));
        List<AdminSummaryResponse> items = paged.items().stream()
                .map(AdminRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }

    @SuppressWarnings("unused")
    @DeleteMapping("/{id}")
    ResponseEntity<ApiResponse<Void>> reserved(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).build();
    }
}
