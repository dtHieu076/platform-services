package com.reportplatform.core.platformconfig.interfaces.rest;

import com.reportplatform.core.platformconfig.application.port.in.CreateConfigUseCase;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigOrThrowUseCase;
import com.reportplatform.core.platformconfig.application.port.in.ListConfigsUseCase;
import com.reportplatform.core.platformconfig.application.port.in.UpdateConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.platformconfig.application.query.ListConfigsQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.application.view.PageView;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.request.CreateConfigRequest;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.request.UpdateConfigRequest;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.response.ConfigResponse;
import com.reportplatform.core.platformconfig.interfaces.rest.mapper.PlatformConfigRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/platform-configs")
class PlatformConfigAdminController {

    private final CreateConfigUseCase createUseCase;
    private final UpdateConfigUseCase updateUseCase;
    private final GetConfigOrThrowUseCase getUseCase;
    private final ListConfigsUseCase listUseCase;

    PlatformConfigAdminController(CreateConfigUseCase createUseCase,
                                  UpdateConfigUseCase updateUseCase,
                                  GetConfigOrThrowUseCase getUseCase,
                                  ListConfigsUseCase listUseCase) {
        this.createUseCase = createUseCase;
        this.updateUseCase = updateUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
    }

    @PostMapping
    ResponseEntity<ApiResponse<ConfigResponse>> create(@Valid @RequestBody CreateConfigRequest req) {
        ConfigView v = createUseCase.execute(PlatformConfigRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(PlatformConfigRestMapper.toResponse(v)));
    }

    @PutMapping("/{key}")
    ResponseEntity<ApiResponse<ConfigResponse>> update(@PathVariable String key,
                                                      @Valid @RequestBody UpdateConfigRequest req) {
        ConfigView v = updateUseCase.execute(PlatformConfigRestMapper.toCommand(key, req));
        return ResponseEntity.ok(ApiResponse.ok(PlatformConfigRestMapper.toResponse(v)));
    }

    @GetMapping("/{key}")
    ResponseEntity<ApiResponse<ConfigResponse>> get(@PathVariable String key) {
        ConfigView v = getUseCase.execute(new GetConfigQuery(key));
        return ResponseEntity.ok(ApiResponse.ok(PlatformConfigRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<ConfigResponse>>> list(
            @RequestParam(required = false) String keyPrefix,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        PageView<ConfigView> paged = listUseCase.execute(new ListConfigsQuery(keyPrefix, page, pageSize));
        List<ConfigResponse> items = paged.items().stream()
                .map(PlatformConfigRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
