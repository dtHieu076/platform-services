package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.CreateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.LlmProviderConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.LlmTestConnectionResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.TestLlmConnectionRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateLlmProviderConfigRequest;
import com.workflowplatform.core.selfhealing.service.LlmProviderConfigService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/config/llm")
@RequiredArgsConstructor
public class SelfHealingLlmProviderController {

  private final LlmProviderConfigService service;
  private final EnvironmentResolver environments;
  private final ActorContextPort actorContext;

  @GetMapping("/providers")
  public ResponseEntity<ApiResponse<List<LlmProviderConfigResponse>>> list(
      @RequestHeader("X-Environment") String environment) {
    return ResponseEntity.ok(ApiResponse.success(service.list(environments.resolve(environment))));
  }

  @GetMapping("/providers/{id}")
  public ResponseEntity<ApiResponse<LlmProviderConfigResponse>> get(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    return ResponseEntity.ok(
        ApiResponse.success(service.get(environments.resolve(environment), id)));
  }

  @PostMapping("/providers")
  public ResponseEntity<ApiResponse<LlmProviderConfigResponse>> create(
      @RequestHeader("X-Environment") String environment,
      @RequestBody CreateLlmProviderConfigRequest request) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(service.create(envId, request, currentActorId())));
  }

  @PutMapping("/providers/{id}")
  public ResponseEntity<ApiResponse<LlmProviderConfigResponse>> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateLlmProviderConfigRequest request) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(service.update(envId, id, request, currentActorId())));
  }

  @DeleteMapping("/providers/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    service.delete(environments.resolve(environment), id, currentActorId());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/providers/{id}/activate")
  public ResponseEntity<ApiResponse<LlmProviderConfigResponse>> activate(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(service.activate(envId, id, currentActorId())));
  }

  @PostMapping("/test-connection")
  public ResponseEntity<ApiResponse<LlmTestConnectionResponse>> testConnection(
      @RequestHeader("X-Environment") String environment,
      @RequestBody(required = false) TestLlmConnectionRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(service.testConnection(environments.resolve(environment), request)));
  }

  private UUID currentActorId() {
    return actorContext.findCurrentActor().map(ActorPrincipal::id).orElse(null);
  }
}
