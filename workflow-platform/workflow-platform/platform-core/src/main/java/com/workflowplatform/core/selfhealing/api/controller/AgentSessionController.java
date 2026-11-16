package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.AgentContracts;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts.AgentSessionResponse;
import com.workflowplatform.core.selfhealing.api.dto.AgentContracts.AnswerAgentQuestionRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import com.workflowplatform.core.selfhealing.service.AgentSessionService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/selfhealing/agent")
public class AgentSessionController {

  private final AgentSessionService service;
  private final EnvironmentResolver env;
  private final ActorContextPort actors;

  @GetMapping("/sessions")
  public ResponseEntity<ApiResponse<List<AgentSessionResponse>>> list(
      @RequestHeader("X-Environment") String envName, @RequestParam UUID failureId) {
    UUID envId = env.resolve(envName);
    return ResponseEntity.ok(ApiResponse.success(service.list(envId, failureId)));
  }

  @GetMapping("/sessions/pending")
  public ResponseEntity<ApiResponse<List<AgentSessionResponse>>> listPending(
      @RequestHeader("X-Environment") String envName) {
    UUID envId = env.resolve(envName);
    return ResponseEntity.ok(ApiResponse.success(service.listPending(envId)));
  }

  @GetMapping("/sessions/{id}")
  public ResponseEntity<ApiResponse<AgentSessionResponse>> detail(
      @RequestHeader("X-Environment") String envName, @PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(service.detail(env.resolve(envName), id)));
  }

  @PostMapping("/failures/{failureId}/investigate")
  public ResponseEntity<ApiResponse<AgentSessionResponse>> investigate(
      @RequestHeader("X-Environment") String envName, @PathVariable UUID failureId) {
    UUID actor = actors.findCurrentActor().map(ActorPrincipal::id).orElse(null);
    return ResponseEntity.ok(
        ApiResponse.success(service.investigate(env.resolve(envName), failureId, actor)));
  }

  @PostMapping("/sessions/{id}/cancel")
  public ResponseEntity<Void> cancel(
      @RequestHeader("X-Environment") String envName,
      @PathVariable UUID id,
      @RequestParam(required = false) String reason) {
    service.cancel(env.resolve(envName), id, reason);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/sessions/{id}/answer")
  public ResponseEntity<ApiResponse<AgentSessionResponse>> answer(
      @RequestHeader("X-Environment") String envName,
      @PathVariable UUID id,
      @RequestBody AnswerAgentQuestionRequest request) {
    UUID actor = actors.findCurrentActor().map(ActorPrincipal::id).orElse(null);
    return ResponseEntity.ok(
        ApiResponse.success(service.answer(env.resolve(envName), id, request.answer(), actor)));
  }

  @GetMapping("/roi")
  public ResponseEntity<
          ApiResponse<
              com.workflowplatform.core.selfhealing.api.dto.AgentContracts
                  .AgentRoiOverviewResponse>>
      roi(
          @RequestHeader("X-Environment") String envName,
          @RequestParam(required = false)
              @org.springframework.format.annotation.DateTimeFormat(
                  iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME)
              java.time.Instant from,
          @RequestParam(required = false)
              @org.springframework.format.annotation.DateTimeFormat(
                  iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME)
              java.time.Instant to) {
    UUID envId = env.resolve(envName);
    return ResponseEntity.ok(ApiResponse.success(service.getRoi(envId, from, to)));
  }

  @GetMapping("/sessions/{id}/report")
  public ResponseEntity<ApiResponse<AgentContracts.AgentReportResponse>> report(
      @RequestHeader("X-Environment") String envName, @PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(service.getReport(env.resolve(envName), id)));
  }

  @GetMapping("/audit-export")
  public ResponseEntity<ApiResponse<List<ConfigContracts.AuditExportRow>>> auditExport(
      @RequestHeader("X-Environment") String envName,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant to) {
    UUID envId = env.resolve(envName);
    return ResponseEntity.ok(ApiResponse.success(service.auditExport(envId, from, to)));
  }
}
