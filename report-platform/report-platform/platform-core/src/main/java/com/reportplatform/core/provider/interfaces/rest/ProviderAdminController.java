package com.reportplatform.core.provider.interfaces.rest;

import com.reportplatform.core.provider.application.command.DeactivateProviderCommand;
import com.reportplatform.core.provider.application.command.RotateProviderApiKeyCommand;
import com.reportplatform.core.provider.application.port.in.DeactivateProviderUseCase;
import com.reportplatform.core.provider.application.port.in.GetProviderUseCase;
import com.reportplatform.core.provider.application.port.in.ListProvidersUseCase;
import com.reportplatform.core.provider.application.port.in.RegisterProviderUseCase;
import com.reportplatform.core.provider.application.port.in.RotateProviderApiKeyUseCase;
import com.reportplatform.core.provider.application.port.in.UpdateProviderUseCase;
import com.reportplatform.core.provider.application.query.GetProviderQuery;
import com.reportplatform.core.provider.application.query.ListProvidersQuery;
import com.reportplatform.core.provider.application.view.PageView;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;
import com.reportplatform.core.provider.application.view.ProviderSummaryView;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.model.ProviderStatus;
import com.reportplatform.core.provider.interfaces.rest.dto.request.RegisterProviderRequest;
import com.reportplatform.core.provider.interfaces.rest.dto.request.UpdateProviderRequest;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderRegisteredResponse;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderResponse;
import com.reportplatform.core.provider.interfaces.rest.dto.response.ProviderSummaryResponse;
import com.reportplatform.core.provider.interfaces.rest.mapper.ProviderRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 * Endpoint admin: quản lý provider registration.
 */
@RestController
@RequestMapping("/api/v1/admin/providers")
class ProviderAdminController {

    private final RegisterProviderUseCase registerProviderUseCase;
    private final RotateProviderApiKeyUseCase rotateProviderApiKeyUseCase;
    private final UpdateProviderUseCase updateProviderUseCase;
    private final DeactivateProviderUseCase deactivateProviderUseCase;
    private final GetProviderUseCase getProviderUseCase;
    private final ListProvidersUseCase listProvidersUseCase;

    ProviderAdminController(RegisterProviderUseCase registerProviderUseCase,
                            RotateProviderApiKeyUseCase rotateProviderApiKeyUseCase,
                            UpdateProviderUseCase updateProviderUseCase,
                            DeactivateProviderUseCase deactivateProviderUseCase,
                            GetProviderUseCase getProviderUseCase,
                            ListProvidersUseCase listProvidersUseCase) {
        this.registerProviderUseCase = registerProviderUseCase;
        this.rotateProviderApiKeyUseCase = rotateProviderApiKeyUseCase;
        this.updateProviderUseCase = updateProviderUseCase;
        this.deactivateProviderUseCase = deactivateProviderUseCase;
        this.getProviderUseCase = getProviderUseCase;
        this.listProvidersUseCase = listProvidersUseCase;
    }

    @PostMapping
    ResponseEntity<ApiResponse<ProviderRegisteredResponse>> register(
            @Valid @RequestBody RegisterProviderRequest req) {
        ProviderRegisteredView v = registerProviderUseCase.execute(ProviderRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(ProviderRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/api-key/rotate")
    ResponseEntity<ApiResponse<ProviderRegisteredResponse>> rotate(@PathVariable UUID id) {
        ProviderRegisteredView v = rotateProviderApiKeyUseCase.execute(new RotateProviderApiKeyCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(ProviderRestMapper.toResponse(v)));
    }

    @PutMapping("/{id}")
    ResponseEntity<ApiResponse<ProviderResponse>> update(@PathVariable UUID id,
                                                        @Valid @RequestBody UpdateProviderRequest req) {
        ProviderView v = updateProviderUseCase.execute(ProviderRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(ProviderRestMapper.toResponse(v)));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<ApiResponse<ProviderResponse>> deactivate(@PathVariable UUID id) {
        ProviderView v = deactivateProviderUseCase.execute(new DeactivateProviderCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(ProviderRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<ProviderResponse>> get(@PathVariable UUID id) {
        ProviderView v = getProviderUseCase.execute(new GetProviderQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(ProviderRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<ProviderSummaryResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ProviderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<ProviderSummaryView> paged = listProvidersUseCase.execute(
                new ListProvidersQuery(tenantId, keyword, status, page, pageSize));
        List<ProviderSummaryResponse> items = paged.items().stream()
                .map(ProviderRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
