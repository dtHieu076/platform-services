package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.port.in.ListServiceHealthChecksUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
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

  private final ListServiceHealthChecksUseCase list;

  @GetMapping
  public ResponseEntity<List<ServiceHealthCheckView>> list(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestParam(defaultValue = "20") int limit) {
    List<ServiceHealthCheckView> views =
        list.execute(new ListServiceHealthChecksQuery(environment, serviceId, limit));
    return ResponseEntity.ok(views);
  }
}
