package com.reportplatform.core.provider;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.provider.dto.ProviderRegistrationResponse;
import com.reportplatform.core.provider.dto.RegisterProviderRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/providers")
@RequiredArgsConstructor
public class ProviderAdminController {

    private final ProviderService providerService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProviderRegistrationResponse>> registerProvider(
            @Valid @RequestBody RegisterProviderRequest request) {
        ProviderRegistrationResponse response = providerService.registerProvider(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/regenerate-key")
    public ResponseEntity<ApiResponse<ApiKeyIssuedResponse>> regenerateKey(
            @PathVariable UUID id) {
        ApiKeyIssuedResponse response = providerService.regenerateKey(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
