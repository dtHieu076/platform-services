package com.workflowplatform.core.notification;

import com.workflowplatform.core.notification.dto.request.CreateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.request.UpdateAlertRuleRequest;
import com.workflowplatform.core.notification.dto.response.AlertRulePageResponse;
import com.workflowplatform.core.notification.dto.response.AlertRuleResponse;
import com.workflowplatform.core.notification.service.AlertRuleService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/alert-rules")
@RequiredArgsConstructor
public class AlertRuleController {

  private final AlertRuleService service;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  @PostMapping
  public ResponseEntity<AlertRuleResponse> create(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody CreateAlertRuleRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(service.create(environmentId, request, actor));
  }

  @GetMapping
  public ResponseEntity<AlertRulePageResponse> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(service.list(environmentId, new ListRequest(page, pageSize)));
  }

  @PutMapping("/{id}")
  public ResponseEntity<AlertRuleResponse> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateAlertRuleRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(service.update(environmentId, id, request, actor));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    service.delete(environmentId, id);
    return ResponseEntity.noContent().build();
  }
}
