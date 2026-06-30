package com.workflow_platform.core.environment;

import com.workflow_platform.core.environment.dto.CreateEnvironmentRequest;
import com.workflow_platform.core.environment.dto.EnvironmentResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/environments")
@RequiredArgsConstructor
@Validated
@Tag(name = "Environments", description = "Endpoints for managing isolated runtime environments (Dev, Staging, Production)")
public class EnvironmentController {

    private final EnvironmentService environmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create Environment", description = "Registers a new runtime environment on the platform.")
    public ApiResponse<EnvironmentResponse> create(@RequestBody @Valid CreateEnvironmentRequest request) {
        return ApiResponse.success(environmentService.create(request));
    }

    @GetMapping
    @Operation(summary = "List Environments", description = "Retrieves all configured environments.")
    public ApiResponse<List<EnvironmentResponse>> list() {
        return ApiResponse.success(environmentService.list());
    }
}