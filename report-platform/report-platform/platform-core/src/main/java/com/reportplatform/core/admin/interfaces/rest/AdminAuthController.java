package com.reportplatform.core.admin.interfaces.rest;

import com.reportplatform.core.admin.application.port.in.LoginUseCase;
import com.reportplatform.core.admin.application.view.LoginResultView;
import com.reportplatform.core.admin.interfaces.rest.dto.request.LoginRequest;
import com.reportplatform.core.admin.interfaces.rest.dto.response.LoginResponse;
import com.reportplatform.core.admin.interfaces.rest.mapper.AdminRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * §6 R6 — PACKAGE-PRIVATE class.
 * Endpoint public (không cần token) — cấu hình pass-through trong SecurityConfig.
 */
@RestController
@RequestMapping("/api/v1/admin/auth")
class AdminAuthController {

    private final LoginUseCase loginUseCase;

    AdminAuthController(LoginUseCase loginUseCase) {
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/login")
    ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest req) {
        LoginResultView view = loginUseCase.execute(AdminRestMapper.toCommand(req));
        return ResponseEntity.ok(ApiResponse.ok(AdminRestMapper.toResponse(view)));
    }
}
