package com.reportplatform.core.sharepermission;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.sharepermission.dto.GrantSharePermissionRequest;
import com.reportplatform.core.sharepermission.dto.SharePermissionResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/share-permissions")
@RequiredArgsConstructor
public class SharePermissionController {

    private final SharePermissionService sharePermissionService;

    @PostMapping
    @Operation(summary = "Cấp quyền chia sẻ báo cáo giữa các tenant")
    public ResponseEntity<ApiResponse<SharePermissionResponse>> grantSharePermission(
            @Valid @RequestBody GrantSharePermissionRequest request) {
        SharePermissionResponse response = sharePermissionService.grantSharePermission(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }
}
