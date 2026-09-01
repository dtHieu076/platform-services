package com.workflowplatform.core.notification.interfaces.rest;

import com.workflowplatform.core.notification.application.command.DeleteWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.port.in.*;
import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.interfaces.rest.mapper.WebhookRestMapper;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateWebhookSubscriptionRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {
    private final CreateWebhookSubscriptionUseCase create; private final DeleteWebhookSubscriptionUseCase delete; private final ListWebhookSubscriptionsUseCase list; private final WebhookRestMapper mapper;
    public WebhookController(CreateWebhookSubscriptionUseCase create, DeleteWebhookSubscriptionUseCase delete, ListWebhookSubscriptionsUseCase list, WebhookRestMapper mapper) { this.create=create; this.delete=delete; this.list=list; this.mapper=mapper; }
    @PostMapping public ResponseEntity<?> create(@RequestHeader("X-Environment") String env, @RequestBody CreateWebhookSubscriptionRequest r) { return ResponseEntity.ok(mapper.toResponse(create.execute(mapper.toCommand(env,r)))); }
    @GetMapping public ResponseEntity<?> list(@RequestHeader("X-Environment") String env, @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int pageSize) { return ResponseEntity.ok(mapper.toResponse(list.execute(new ListWebhookSubscriptionsQuery(env,page,pageSize)))); }
    @DeleteMapping("/{id}") public ResponseEntity<?> delete(@RequestHeader("X-Environment") String env, @PathVariable UUID id) { delete.execute(new DeleteWebhookSubscriptionCommand(env,id)); return ResponseEntity.noContent().build(); }
}
