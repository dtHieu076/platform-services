package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.FeatureFlagResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.LlmProviderConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PerformanceAlertConfigDto;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PolicyConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.RedactionConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.SelfHealingConfigDetailResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateFeatureFlagRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdatePolicyConfigRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateRedactionConfigRequest;
import com.workflowplatform.core.selfhealing.service.LlmProviderConfigService;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/config")
@RequiredArgsConstructor
public class SelfHealingEnvConfigController {

  private final SelfHealingEnvironmentConfigService envConfig;
  private final LlmProviderConfigService llmProviders;
  private final EnvironmentResolver environments;

  @GetMapping("/detail")
  public ResponseEntity<ApiResponse<SelfHealingConfigDetailResponse>> detail(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environments.resolve(environment);
    List<LlmProviderConfigResponse> all = llmProviders.list(envId);
    LlmProviderConfigResponse active =
        all.stream().filter(LlmProviderConfigResponse::active).findFirst().orElse(null);
    return ResponseEntity.ok(
        ApiResponse.success(
            new SelfHealingConfigDetailResponse(
                active,
                all,
                envConfig.getPolicy(envId),
                envConfig.getRedaction(envId),
                envConfig.getFeatureFlag(envId))));
  }

  @GetMapping("/performance-alert")
  public ResponseEntity<ApiResponse<PerformanceAlertConfigDto>> getPerformanceAlert(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(
            envConfig.getPerformanceAlertConfig(environments.resolve(environment))));
  }

  @GetMapping("/autonomy-progression")
  public ResponseEntity<ApiResponse<ConfigContracts.AutonomyProgressionResponse>>
      getAutonomyProgression(@RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.getAutonomyProgression(environments.resolve(environment))));
  }

  @PutMapping("/performance-alert")
  public ResponseEntity<ApiResponse<PerformanceAlertConfigDto>> updatePerformanceAlert(
      @RequestHeader("X-Environment") String environment,
      @RequestBody PerformanceAlertConfigDto request) {
    return ResponseEntity.ok(
        ApiResponse.success(
            envConfig.updatePerformanceAlertConfig(environments.resolve(environment), request)));
  }

  @GetMapping("/policy")
  public ResponseEntity<ApiResponse<PolicyConfigResponse>> getPolicy(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.getPolicy(environments.resolve(environment))));
  }

  @PutMapping("/policy")
  public ResponseEntity<ApiResponse<PolicyConfigResponse>> updatePolicy(
      @RequestHeader("X-Environment") String environment,
      @RequestBody UpdatePolicyConfigRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.updatePolicy(environments.resolve(environment), request)));
  }

  @GetMapping("/redaction")
  public ResponseEntity<ApiResponse<RedactionConfigResponse>> getRedaction(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.getRedaction(environments.resolve(environment))));
  }

  @PutMapping("/redaction")
  public ResponseEntity<ApiResponse<RedactionConfigResponse>> updateRedaction(
      @RequestHeader("X-Environment") String environment,
      @RequestBody UpdateRedactionConfigRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.updateRedaction(environments.resolve(environment), request)));
  }

  @GetMapping("/feature-flag")
  public ResponseEntity<ApiResponse<FeatureFlagResponse>> getFeatureFlag(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(
        ApiResponse.success(envConfig.getFeatureFlag(environments.resolve(environment))));
  }

  @PutMapping("/feature-flag")
  public ResponseEntity<ApiResponse<FeatureFlagResponse>> updateFeatureFlag(
      @RequestHeader("X-Environment") String environment,
      @RequestBody UpdateFeatureFlagRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(
            envConfig.updateFeatureFlag(environments.resolve(environment), request)));
  }

  @PutMapping("/autonomy-level")
  public ResponseEntity<ApiResponse<ConfigContracts.AutonomyProgressionResponse>>
      updateAutonomyLevel(
          @RequestHeader("X-Environment") String environment,
          @RequestBody ConfigContracts.UpdateAutonomyLevelRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(
            envConfig.updateAutonomyLevel(environments.resolve(environment), request.level())));
  }
}
