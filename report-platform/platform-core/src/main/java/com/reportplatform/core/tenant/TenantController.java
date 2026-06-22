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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    @Operation(summary = "Táº¡o tenant má»›i")
    public ResponseEntity<ApiResponse<TenantResponse>> createTenant(
            @Valid @RequestBody CreateTenantRequest request) {
        TenantResponse response = tenantService.createTenant(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cáº­p nháº­t tráº¡ng thÃ¡i tenant (ACTIVE/SUSPENDED/DEACTIVATED)")
    public ResponseEntity<ApiResponse<TenantResponse>> updateTenantStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantStatusRequest request) {
        TenantResponse response = tenantService.updateTenantStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Láº¥y danh sÃ¡ch táº¥t cáº£ cÃ¡c tenant")
    public ResponseEntity<ApiResponse<List<TenantResponse>>> getAllTenants() {
        List<TenantResponse> response = tenantService.getAllTenants();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
