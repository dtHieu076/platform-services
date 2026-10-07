package com.workflowplatform.core.integration.interfaces.rest;
import com.workflowplatform.core.integration.application.command.*;
import com.workflowplatform.core.integration.application.port.in.*;
import com.workflowplatform.core.integration.application.port.out.CurrentActorPort;
import com.workflowplatform.core.integration.application.query.*;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServicePermissionRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.*;
import com.workflowplatform.core.shared.application.error.*;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/services/{serviceId}/permissions")
public class ServicePermissionController {
 private final ReplaceServiceProcessPermissionsUseCase replaceProcess; private final ReplaceServiceTopicPermissionsUseCase replaceTopic; private final ListServiceProcessPermissionsUseCase listProcess; private final ListServiceTopicPermissionsUseCase listTopic; private final GrantServiceTopicPermissionUseCase grantTopic; private final RevokeServiceTopicPermissionUseCase revokeTopic; private final CurrentActorPort actors; private final ServicePermissionRestMapper mapper;
 public ServicePermissionController(ReplaceServiceProcessPermissionsUseCase rp,ReplaceServiceTopicPermissionsUseCase rt,ListServiceProcessPermissionsUseCase lp,ListServiceTopicPermissionsUseCase lt,GrantServiceTopicPermissionUseCase gt,RevokeServiceTopicPermissionUseCase rv,CurrentActorPort a,ServicePermissionRestMapper m){replaceProcess=rp;replaceTopic=rt;listProcess=lp;listTopic=lt;grantTopic=gt;revokeTopic=rv;actors=a;mapper=m;}
 private UUID requireAdmin(){if(!actors.platformAdmin())throw BusinessException.of(ErrorCode.ACCESS_DENIED,"Only Platform Admin can manage service permissions");return actors.currentActorId();}
 @GetMapping("/processes") public ResponseEntity<?> listProcess(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId){return ResponseEntity.ok(listProcess.execute(new ListServiceProcessPermissionsQuery(e,serviceId)));}
 @PutMapping("/processes") public ResponseEntity<?> replaceProcess(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId,@RequestBody ReplaceServiceProcessPermissionsRequest r){return ResponseEntity.ok(replaceProcess.execute(new ReplaceServiceProcessPermissionsCommand(e,serviceId,r.processDefinitionIds(),r.reason(),requireAdmin())));}
 @GetMapping("/topics") public ResponseEntity<?> listTopic(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId){return ResponseEntity.ok(listTopic.execute(new ListServiceTopicPermissionsQuery(e,serviceId)));}
 @PutMapping("/topics") public ResponseEntity<?> replaceTopic(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId,@RequestBody ReplaceServiceTopicPermissionsRequest r){return ResponseEntity.ok(replaceTopic.execute(new ReplaceServiceTopicPermissionsCommand(e,serviceId,r.topicNames(),r.reason(),requireAdmin())));}
 @PostMapping("/topics") public ResponseEntity<?> grantTopic(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId,@Valid @RequestBody GrantServiceTopicPermissionRequest r){return ResponseEntity.ok(mapper.toResponse(grantTopic.execute(new GrantServiceTopicPermissionCommand(e,serviceId,r.topicId(),requireAdmin()))));}
 @DeleteMapping("/topics/{permissionId}") public ResponseEntity<Void> revokeTopic(@RequestHeader("X-Environment")String e,@PathVariable UUID serviceId,@PathVariable UUID permissionId){revokeTopic.execute(new RevokeServiceTopicPermissionCommand(e,serviceId,permissionId,requireAdmin()));return ResponseEntity.noContent().build();}
}
