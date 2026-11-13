package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.AnalyticsContracts.AnalyticsOverviewResponse;
import com.workflowplatform.core.selfhealing.service.AnalyticsService;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

  private final AnalyticsService service;
  private final EnvironmentResolver environments;

  @GetMapping("/overview")
  public ResponseEntity<ApiResponse<AnalyticsOverviewResponse>> overview(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(service.overview(envId)));
  }
}
