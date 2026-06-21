package com.reportplatform.core.tenant;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.tenant.dto.CreateTenantRequest;
import com.reportplatform.core.tenant.dto.TenantResponse;
import com.reportplatform.core.tenant.dto.UpdateTenantStatusRequest;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    @Operation(summary = "Tạo tenant mới")
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
            @Valid @RequestBody CreateTenantRequest request) {
        TenantResponse response = tenantService.createTenant(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cập nhật trạng thái tenant (ACTIVE/SUSPENDED/DEACTIVATED)")
    public ResponseEntity<ApiResponse<TenantResponse>> updateTenantStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantStatusRequest request) {
        TenantResponse response = tenantService.updateTenantStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
