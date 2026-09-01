package com.workflowplatform.core.integration.interfaces.rest;

import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.interfaces.rest.mapper.ServiceRestMapper;
import com.workflowplatform.core.integration.interfaces.rest.request.GenerateServiceCredentialRequest;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services/{serviceId}/credentials")
public class ServiceCredentialController {
    private final GenerateServiceCredentialUseCase generate;
    private final ListServiceCredentialsUseCase list;
    private final ServiceRestMapper mapper;

    public ServiceCredentialController(GenerateServiceCredentialUseCase generate, ListServiceCredentialsUseCase list, ServiceRestMapper mapper) {
        this.generate = generate;
        this.list = list;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestHeader("X-Environment") String environment, @PathVariable UUID serviceId) {
        return ResponseEntity.ok(list.execute(new ListServiceCredentialsQuery(environment, serviceId)));
    }

    @PostMapping
    public ResponseEntity<?> generate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID serviceId,
            @RequestBody GenerateServiceCredentialRequest request) {
        return ResponseEntity.ok(mapper.toResponse(generate.execute(mapper.toCommand(environment, serviceId, request, new UUID(0L, 0L)))));
    }
}
