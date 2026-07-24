package com.workflowplatform.core.worker;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.worker.dto.WorkerResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST controller exposing the live worker roster to AdminUI (Vòng 8 Lượt 1).
 *
 * <p>
 * Auth: the endpoint sits under {@code /api/v1/workers} and inherits
 * the default security filter chain, which requires a Bearer JWT
 * (AdminUI user). Satellite services calling with only an X-Api-Key
 * receive 403; the endpoint is intentionally not part of the
 * {@code /sdk/*} surface.
 */
@RestController
@RequestMapping("/api/v1/workers")
@RequiredArgsConstructor
@Tag(name = "Worker", description = "Live worker roster (Vòng 8 Lượt 1 observability)")
public class WorkerController {

    private final WorkerService workerService;

    @Operation(summary = "List active workers", description = "Vòng 8 Lượt 1: list workers currently registered in the Redis registry, "
            + "optionally filtered by environment, service, or topic")
    @GetMapping
    public ResponseEntity<ApiResponse<List<WorkerResponse>>> list(
            @RequestParam(value = "environment", required = false) String environment,
            @RequestParam(value = "serviceId", required = false) UUID serviceId,
            @RequestParam(value = "topic", required = false) String topic) {
        List<WorkerResponse> workers = workerService.list(environment, serviceId, topic);
        return ResponseEntity.ok(ApiResponse.success(workers));
    }
}