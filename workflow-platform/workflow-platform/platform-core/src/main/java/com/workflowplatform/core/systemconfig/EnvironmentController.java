package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.systemconfig.dto.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.EnvironmentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for Environment management (UC-44).
 * Environments isolate data between dev/staging/production.
 */
@RestController
@RequestMapping("/api/v1/environments")
@RequiredArgsConstructor
@Tag(name = "Environment", description = "APIs for managing dev/staging/production environments")
public class EnvironmentController {

    private final EnvironmentService environmentService;

    @Operation(summary = "Create a new environment", description = "UC-44: register a new operating environment")
    @PostMapping
    public ResponseEntity<ApiResponse<EnvironmentResponse>> create(
            @Valid @RequestBody CreateEnvironmentRequest request) {
        EnvironmentResponse response = environmentService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List environments", description = "UC-44: list all registered environments")
    @GetMapping
    public ResponseEntity<ApiResponse<List<EnvironmentResponse>>> list() {
        List<EnvironmentResponse> response = environmentService.list();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
