package com.reportplatform.core.admin;

import com.reportplatform.core.admin.dto.AdminLoginRequest;
import com.reportplatform.core.admin.dto.AdminLoginResponse;
import com.reportplatform.core.common.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminUserService adminUserService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập quản trị viên")
    public ResponseEntity<ApiResponse<AdminLoginResponse>> login(
            @Valid @RequestBody AdminLoginRequest request) {
        AdminLoginResponse response = adminUserService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
