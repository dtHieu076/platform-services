package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.dashboard.dto.response.DashboardOverviewResponse;
import com.workflowplatform.core.dashboard.service.DashboardQueryService;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "APIs for the real-time platform health overview")
public class DashboardController {

  private final DashboardQueryService queryService;
  private final EnvironmentResolver environmentResolver;

  @Operation(
      summary = "Get dashboard overview",
      description =
          "UC-53: running instance count, open incidents, job throughput,"
              + " top failing processes, sync consumer lag")
  @GetMapping("/overview")
  public ResponseEntity<ApiResponse<DashboardOverviewResponse>> overview(
      @RequestHeader("X-Environment") String environment) {

    UUID environmentId = environmentResolver.resolve(environment);

    return ResponseEntity.ok(ApiResponse.success(queryService.overview(environmentId)));
  }
}
