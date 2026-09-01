package com.workflowplatform.core.notification.interfaces.rest;

import com.workflowplatform.core.notification.application.command.DeleteAlertRuleCommand;
import com.workflowplatform.core.notification.application.port.in.*;
import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.interfaces.rest.mapper.AlertRuleRestMapper;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateAlertRuleRequest;
import com.workflowplatform.core.notification.interfaces.rest.request.UpdateAlertRuleRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/alert-rules")
public class AlertRuleController {

    private final CreateAlertRuleUseCase create; 
    private final UpdateAlertRuleUseCase update; 
    private final DeleteAlertRuleUseCase delete; 
    private final ListAlertRulesUseCase list; 
    private final AlertRuleRestMapper mapper;

    public AlertRuleController(
        CreateAlertRuleUseCase create, 
        UpdateAlertRuleUseCase update, 
        DeleteAlertRuleUseCase delete, 
        ListAlertRulesUseCase list, 
        AlertRuleRestMapper mapper
    ) { 
            this.create=create; 
            this.update=update; 
            this.delete=delete; 
            this.list=list; 
            this.mapper=mapper; 
    }

    @PostMapping 
    public ResponseEntity<?> create(
        @RequestHeader("X-Environment") 
        String env, 
        @RequestBody CreateAlertRuleRequest r
    ) { 
        return ResponseEntity.ok(mapper.toResponse(create.execute(mapper.toCommand(env,r)))); 
    }

    @GetMapping public ResponseEntity<?> list(@RequestHeader("X-Environment") String env, @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int pageSize) { return ResponseEntity.ok(mapper.toResponse(list.execute(new ListAlertRulesQuery(env,page,pageSize)))); }
    @PutMapping("/{id}") public ResponseEntity<?> update(@RequestHeader("X-Environment") String env, @PathVariable UUID id, @RequestBody UpdateAlertRuleRequest r) { return ResponseEntity.ok(mapper.toResponse(update.execute(mapper.toCommand(env,id,r)))); }
    @DeleteMapping("/{id}") public ResponseEntity<?> delete(@RequestHeader("X-Environment") String env, @PathVariable UUID id) { delete.execute(new DeleteAlertRuleCommand(env,id)); return ResponseEntity.noContent().build(); }
}
