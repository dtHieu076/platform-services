package com.workflowplatform.core.identityaccess.authentication.interfaces.rest;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.LocalLoginUseCase;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.AuthenticationRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.AuthenticationResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final LocalLoginUseCase loginUseCase;
    private final AuthenticationRestMapper mapper;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthenticationResponse>> login(
            @Valid @RequestBody LocalLoginRequest request,
            HttpServletRequest httpServletRequest) {
        String clientIp = resolveClientIp(httpServletRequest);
        String userAgent = Optional.ofNullable(httpServletRequest)
                .map(req -> req.getHeader("User-Agent"))
                .orElse("unknown");

        var command = mapper.toCommand(request, clientIp, userAgent);
        var view = loginUseCase.execute(command);
        var response = mapper.toResponse(view);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null)
            return "unknown";

        return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
                .filter(ip -> !ip.isBlank())
                .map(ip -> ip.split(",")[0].trim())
                .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
    }
}