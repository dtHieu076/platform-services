package com.workflowplatform.core.notification.interfaces.rest;

import com.workflowplatform.core.notification.application.command.DeleteNotificationChannelCommand;
import com.workflowplatform.core.notification.application.port.in.*;
import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.interfaces.rest.mapper.NotificationChannelRestMapper;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateNotificationChannelRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notification-channels")
public class NotificationChannelController {
    private final CreateNotificationChannelUseCase create; private final DeleteNotificationChannelUseCase delete; private final ListNotificationChannelsUseCase list; private final NotificationChannelRestMapper mapper;
    public NotificationChannelController(CreateNotificationChannelUseCase create, DeleteNotificationChannelUseCase delete, ListNotificationChannelsUseCase list, NotificationChannelRestMapper mapper) { this.create=create; this.delete=delete; this.list=list; this.mapper=mapper; }
    @PostMapping public ResponseEntity<?> create(@RequestHeader("X-Environment") String env, @RequestBody CreateNotificationChannelRequest r) { return ResponseEntity.ok(mapper.toResponse(create.execute(mapper.toCommand(env,r)))); }
    @GetMapping public ResponseEntity<?> list(@RequestHeader("X-Environment") String env, @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int pageSize) { return ResponseEntity.ok(mapper.toResponse(list.execute(new ListNotificationChannelsQuery(env,page,pageSize)))); }
    @DeleteMapping("/{id}") public ResponseEntity<?> delete(@RequestHeader("X-Environment") String env, @PathVariable UUID id) { delete.execute(new DeleteNotificationChannelCommand(env,id)); return ResponseEntity.noContent().build(); }
}
