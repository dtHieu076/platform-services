package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.command.GrantServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.command.ReplaceServiceProcessPermissionsCommand;
import com.workflowplatform.core.integration.application.command.ReplaceServiceTopicPermissionsCommand;
import com.workflowplatform.core.integration.application.command.RevokeServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.port.in.GrantServiceTopicPermissionUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.RevokeServiceTopicPermissionUseCase;
import com.workflowplatform.core.integration.application.port.out.CurrentActorPort;
import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.interfaces.rest.request.GrantServiceTopicPermissionRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.ReplaceServiceTopicPermissionsRequest;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/permissions")
@RequiredArgsConstructor
public class ServicePermissionController {

  private final ReplaceServiceProcessPermissionsUseCase replaceProcess;
  private final ReplaceServiceTopicPermissionsUseCase replaceTopic;
  private final ListServiceProcessPermissionsUseCase listProcess;
  private final ListServiceTopicPermissionsUseCase listTopic;
  private final GrantServiceTopicPermissionUseCase grantTopic;
  private final RevokeServiceTopicPermissionUseCase revokeTopic;
  private final CurrentActorPort actors;

  private UUID requireAdmin() {
    if (!actors.platformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Only Platform Admin can manage service permissions");
    }
    return actors.currentActorId();
  }

  @GetMapping("/processes")
  public ResponseEntity<List<ServiceProcessPermissionView>> listProcess(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
    List<ServiceProcessPermissionView> views =
        listProcess.execute(new ListServiceProcessPermissionsQuery(environment, serviceId));
    return ResponseEntity.ok(views);
  }

  @PutMapping("/processes")
  public ResponseEntity<List<ServiceProcessPermissionView>> replaceProcess(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestBody ReplaceServiceProcessPermissionsRequest request) {
    List<ServiceProcessPermissionView> views =
        replaceProcess.execute(
            new ReplaceServiceProcessPermissionsCommand(
                environment,
                serviceId,
                request.processDefinitionIds(),
                request.reason(),
                requireAdmin()));
    return ResponseEntity.ok(views);
  }

  @GetMapping("/topics")
  public ResponseEntity<List<ServiceTopicPermissionView>> listTopic(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
    List<ServiceTopicPermissionView> views =
        listTopic.execute(new ListServiceTopicPermissionsQuery(environment, serviceId));
    return ResponseEntity.ok(views);
  }

  @PutMapping("/topics")
  public ResponseEntity<List<ServiceTopicPermissionView>> replaceTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @RequestBody ReplaceServiceTopicPermissionsRequest request) {
    List<ServiceTopicPermissionView> views =
        replaceTopic.execute(
            new ReplaceServiceTopicPermissionsCommand(
                environment, serviceId, request.topicNames(), request.reason(), requireAdmin()));
    return ResponseEntity.ok(views);
  }

  @PostMapping("/topics")
  public ResponseEntity<ServiceTopicPermissionView> grantTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @Valid @RequestBody GrantServiceTopicPermissionRequest request) {
    ServiceTopicPermissionView view =
        grantTopic.execute(
            new GrantServiceTopicPermissionCommand(
                environment, serviceId, request.topicId(), requireAdmin()));
    return ResponseEntity.ok(view);
  }

  @DeleteMapping("/topics/{permissionId}")
  public ResponseEntity<Void> revokeTopic(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID serviceId,
      @PathVariable UUID permissionId) {
    revokeTopic.execute(
        new RevokeServiceTopicPermissionCommand(
            environment, serviceId, permissionId, requireAdmin()));
    return ResponseEntity.noContent().build();
  }
}
