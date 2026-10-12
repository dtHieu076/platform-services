package com.workflowplatform.core.integration;

import com.workflowplatform.core.integration.dto.response.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.service.ServiceQueryService;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/health-checks")
@RequiredArgsConstructor
public class ServiceHealthController {

  private final ServiceQueryService queryService;
  private final EnvironmentResolver environmentResolver;

  @GetMapping
  public ResponseEntity<List<ServiceHealthCheckResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestParam(defaultValue = "20") int limit) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(queryService.listHealthChecks(environmentId, serviceId, limit));
  }
}
