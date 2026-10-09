package com.workflowplatform.core.dashboard.interfaces.rest;

import com.workflowplatform.core.dashboard.application.port.in.GetDashboardOverviewUseCase;
import com.workflowplatform.core.dashboard.application.query.GetDashboardOverviewQuery;
import com.workflowplatform.core.dashboard.application.view.DashboardOverviewView;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

  private final GetDashboardOverviewUseCase overview;

  @Operation(
      summary = "Get dashboard overview",
      description =
          "UC-53: running instance count, open incidents, job throughput,"
              + " top failing processes, sync consumer lag")
  @GetMapping("/overview")
  public ResponseEntity<ApiResponse<DashboardOverviewView>> overview(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(overview.execute(new GetDashboardOverviewQuery(environment))));
  }
}
