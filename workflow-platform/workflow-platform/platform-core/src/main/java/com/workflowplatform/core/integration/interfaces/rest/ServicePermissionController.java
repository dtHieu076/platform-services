package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.command.ReplaceServiceProcessPermissionsCommand;
import com.workflowplatform.core.integration.application.command.ReplaceServiceTopicPermissionsCommand;
import com.workflowplatform.core.integration.application.port.in.ListServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.interfaces.rest.request.ReplaceServiceProcessPermissionsRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.ReplaceServiceTopicPermissionsRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/permissions")
public class ServicePermissionController {
    private final ReplaceServiceProcessPermissionsUseCase replaceProcess;
    private final ReplaceServiceTopicPermissionsUseCase replaceTopic;
    private final ListServiceProcessPermissionsUseCase listProcess;
    private final ListServiceTopicPermissionsUseCase listTopic;

    public ServicePermissionController(
            ReplaceServiceProcessPermissionsUseCase replaceProcess,
            ReplaceServiceTopicPermissionsUseCase replaceTopic,
            ListServiceProcessPermissionsUseCase listProcess,
            ListServiceTopicPermissionsUseCase listTopic) {
        this.replaceProcess = replaceProcess;
        this.replaceTopic = replaceTopic;
        this.listProcess = listProcess;
        this.listTopic = listTopic;
    }

    @GetMapping("/processes")
    public ResponseEntity<?> listProcess(@RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
        return ResponseEntity.ok(listProcess.execute(new ListServiceProcessPermissionsQuery(environment, serviceId)));
    }

    @PutMapping("/processes")
    public ResponseEntity<?> replaceProcess(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID serviceId,
            @RequestBody ReplaceServiceProcessPermissionsRequest request) {
        return ResponseEntity.ok(replaceProcess.execute(new ReplaceServiceProcessPermissionsCommand(
                environment, serviceId, request.processDefinitionIds(), request.reason(), new UUID(0L, 0L))));
    }

    @GetMapping("/topics")
    public ResponseEntity<?> listTopic(@RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
        return ResponseEntity.ok(listTopic.execute(new ListServiceTopicPermissionsQuery(environment, serviceId)));
    }

    @PutMapping("/topics")
    public ResponseEntity<?> replaceTopic(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID serviceId,
            @RequestBody ReplaceServiceTopicPermissionsRequest request) {
        return ResponseEntity.ok(replaceTopic.execute(new ReplaceServiceTopicPermissionsCommand(
                environment, serviceId, request.topicNames(), request.reason(), new UUID(0L, 0L))));
    }
}
