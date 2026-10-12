package com.workflowplatform.core.notification;

import com.workflowplatform.core.notification.dto.request.CreateNotificationChannelRequest;
import com.workflowplatform.core.notification.dto.request.ListRequest;
import com.workflowplatform.core.notification.dto.response.NotificationChannelPageResponse;
import com.workflowplatform.core.notification.dto.response.NotificationChannelResponse;
import com.workflowplatform.core.notification.service.NotificationChannelService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notification-channels")
@RequiredArgsConstructor
public class NotificationChannelController {

  private final NotificationChannelService service;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  @PostMapping
  public ResponseEntity<NotificationChannelResponse> create(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody CreateNotificationChannelRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(service.create(environmentId, request, actor));
  }

  @GetMapping
  public ResponseEntity<NotificationChannelPageResponse> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(service.list(environmentId, new ListRequest(page, pageSize)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    service.delete(environmentId, id);
    return ResponseEntity.noContent().build();
  }
}
