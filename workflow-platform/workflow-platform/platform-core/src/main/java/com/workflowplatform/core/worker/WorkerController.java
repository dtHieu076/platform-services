package com.workflowplatform.core.worker;

import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import com.workflowplatform.core.worker.dto.request.ListWorkersRequest;
import com.workflowplatform.core.worker.dto.response.WorkerResponse;
import com.workflowplatform.core.worker.service.WorkerQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workers")
@Tag(name = "Worker", description = "Live worker roster observability")
@RequiredArgsConstructor
public class WorkerController {

  private final WorkerQueryService queryService;
  private final EnvironmentResolver environmentResolver;

  @Operation(
      summary = "List active workers",
      description =
          "List workers currently registered in the Redis registry, optionally filtered"
              + " by environment, service, or topic")
  @GetMapping
  public ResponseEntity<ApiResponse<List<WorkerResponse>>> list(
      @RequestParam(value = "environment", required = false) String environment,
      @RequestParam(value = "serviceId", required = false) UUID serviceId,
      @RequestParam(value = "topic", required = false) String topic) {

    // environment optional — nếu null/blank thì không filter theo environment
    UUID environmentId =
        environment == null || environment.isBlank()
            ? null
            : environmentResolver.resolve(environment);

    ListWorkersRequest request = new ListWorkersRequest(environmentId, serviceId, topic);

    List<WorkerResponse> views = queryService.list(request);

    return ResponseEntity.ok(ApiResponse.success(views));
  }
}
