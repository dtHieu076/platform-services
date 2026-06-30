package com.reportplatform.core.sharepermission;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/share-permissions")
@RequiredArgsConstructor
public class SharePermissionController {

    private final SharePermissionService sharePermissionService;

    @PostMapping
    @Operation(summary = "Cấp quyền chia sẻ báo cáo chéo giữa các Tenant")
    public ResponseEntity<ApiResponse<SharePermissionResponse>> grantSharePermission(
            @Valid @RequestBody GrantSharePermissionRequest request) {
        SharePermissionResponse response = sharePermissionService.grantSharePermission(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách các quyền chia sẻ báo cáo chéo")
    public ResponseEntity<ApiResponse<List<SharePermissionResponse>>> getAllSharePermissions() {
        List<SharePermissionResponse> response = sharePermissionService.getAllSharePermissions();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
