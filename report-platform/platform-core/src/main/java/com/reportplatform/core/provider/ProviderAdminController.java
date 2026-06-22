package com.reportplatform.core.provider;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/providers")
@RequiredArgsConstructor
public class ProviderAdminController {

    private final ProviderService providerService;

    @PostMapping
    @Operation(summary = "ÄÄƒng kÃ½ provider má»›i cho tenant")
    public ResponseEntity<ApiResponse<ProviderRegistrationResponse>> registerProvider(
            @Valid @RequestBody RegisterProviderRequest request) {
        ProviderRegistrationResponse response = providerService.registerProvider(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/regenerate-key")
    @Operation(summary = "Táº¡o láº¡i API key cho provider")
    public ResponseEntity<ApiResponse<ApiKeyIssuedResponse>> regenerateKey(
            @PathVariable UUID id) {
        ApiKeyIssuedResponse response = providerService.regenerateKey(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Láº¥y danh sÃ¡ch cÃ¡c nhÃ  cung cáº¥p dá»¯ liá»‡u")
    public ResponseEntity<ApiResponse<List<ProviderRegistrationResponse>>> getAllProviders() {
        List<ProviderRegistrationResponse> response = providerService.getAllProviders();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
