package com.workflowplatform.core.worker.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.worker.application.port.in.ListWorkersUseCase;
import com.workflowplatform.core.worker.interfaces.rest.mapper.WorkerRestMapper;
import com.workflowplatform.core.worker.interfaces.rest.request.ListWorkersRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workers")
@Tag(name = "Worker", description = "Live worker roster observability")
public class WorkerController {
    private final ListWorkersUseCase listWorkers;
    private final WorkerRestMapper mapper;

    public WorkerController(ListWorkersUseCase listWorkers, WorkerRestMapper mapper) {
        this.listWorkers = listWorkers;
        this.mapper = mapper;
    }

    @Operation(summary = "List active workers", description = "List workers currently registered in the Redis registry, optionally filtered by environment, service, or topic")
    @GetMapping
    public ResponseEntity<ApiResponse<List>> list(
        @RequestParam(value = "environment", required = false) String environment,
        @RequestParam(value = "serviceId", required = false) UUID serviceId,
        @RequestParam(value = "topic", required = false) String topic) {
        var request = new ListWorkersRequest(environment, serviceId, topic);
        List response = listWorkers.execute(mapper.toQuery(request)).stream().map(mapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
