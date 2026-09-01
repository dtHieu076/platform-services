package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.EnvironmentRestMapper;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.CreateEnvironmentRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/environments")
public class EnvironmentController {
    private final CreateEnvironmentUseCase create;
    private final ListEnvironmentsUseCase list;
    private final EnvironmentRestMapper mapper;

    public EnvironmentController(CreateEnvironmentUseCase create, ListEnvironmentsUseCase list, EnvironmentRestMapper mapper) {
        this.create = create;
        this.list = list;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateEnvironmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(create.execute(mapper.toCommand(request)))));
    }

    @GetMapping
    public ResponseEntity<?> list() {
        return ResponseEntity.ok(ApiResponse.success(list.execute().stream().map(mapper::toResponse).toList()));
    }
}
