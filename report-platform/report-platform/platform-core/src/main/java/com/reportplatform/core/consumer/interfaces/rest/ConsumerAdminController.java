package com.reportplatform.core.consumer.interfaces.rest;

import com.reportplatform.core.consumer.application.command.DeactivateConsumerCommand;
import com.reportplatform.core.consumer.application.command.RotateConsumerApiKeyCommand;
import com.reportplatform.core.consumer.application.command.RotateConsumerWebhookSecretCommand;
import com.reportplatform.core.consumer.application.port.in.DeactivateConsumerUseCase;
import com.reportplatform.core.consumer.application.port.in.GetConsumerUseCase;
import com.reportplatform.core.consumer.application.port.in.ListConsumersUseCase;
import com.reportplatform.core.consumer.application.port.in.RegisterConsumerUseCase;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerApiKeyUseCase;
import com.reportplatform.core.consumer.application.port.in.RotateConsumerWebhookSecretUseCase;
import com.reportplatform.core.consumer.application.port.in.UpdateConsumerUseCase;
import com.reportplatform.core.consumer.application.query.GetConsumerQuery;
import com.reportplatform.core.consumer.application.query.ListConsumersQuery;
import com.reportplatform.core.consumer.application.view.ConsumerRegisteredView;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.application.view.PageView;
import com.reportplatform.core.consumer.application.view.WebhookSecretRotatedView;
import com.reportplatform.core.consumer.domain.model.ConsumerStatus;
import com.reportplatform.core.consumer.interfaces.rest.dto.request.RegisterConsumerRequest;
import com.reportplatform.core.consumer.interfaces.rest.dto.request.UpdateConsumerRequest;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerRegisteredResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.ConsumerSummaryResponse;
import com.reportplatform.core.consumer.interfaces.rest.dto.response.WebhookSecretRotatedResponse;
import com.reportplatform.core.consumer.interfaces.rest.mapper.ConsumerRestMapper;
import com.reportplatform.core.security.aspect.RequireRole;
import com.reportplatform.core.security.model.SecurityRole;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/consumers")
class ConsumerAdminController {

    private final RegisterConsumerUseCase registerConsumerUseCase;
    private final RotateConsumerApiKeyUseCase rotateApiKeyUseCase;
    private final RotateConsumerWebhookSecretUseCase rotateWebhookSecretUseCase;
    private final UpdateConsumerUseCase updateConsumerUseCase;
    private final DeactivateConsumerUseCase deactivateConsumerUseCase;
    private final GetConsumerUseCase getConsumerUseCase;
    private final ListConsumersUseCase listConsumersUseCase;

    ConsumerAdminController(RegisterConsumerUseCase registerConsumerUseCase,
                            RotateConsumerApiKeyUseCase rotateApiKeyUseCase,
                            RotateConsumerWebhookSecretUseCase rotateWebhookSecretUseCase,
                            UpdateConsumerUseCase updateConsumerUseCase,
                            DeactivateConsumerUseCase deactivateConsumerUseCase,
                            GetConsumerUseCase getConsumerUseCase,
                            ListConsumersUseCase listConsumersUseCase) {
        this.registerConsumerUseCase = registerConsumerUseCase;
        this.rotateApiKeyUseCase = rotateApiKeyUseCase;
        this.rotateWebhookSecretUseCase = rotateWebhookSecretUseCase;
        this.updateConsumerUseCase = updateConsumerUseCase;
        this.deactivateConsumerUseCase = deactivateConsumerUseCase;
        this.getConsumerUseCase = getConsumerUseCase;
        this.listConsumersUseCase = listConsumersUseCase;
    }

    @PostMapping
    @RequireRole(SecurityRole.OPERATOR)   // US-07
    ResponseEntity<ApiResponse<ConsumerRegisteredResponse>> register(
            @Valid @RequestBody RegisterConsumerRequest req) {
        ConsumerRegisteredView v = registerConsumerUseCase.execute(ConsumerRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/api-key/rotate")
    @RequireRole(SecurityRole.OPERATOR)   // US-08 G2
    ResponseEntity<ApiResponse<ConsumerRegisteredResponse>> rotateApiKey(@PathVariable UUID id) {
        ConsumerRegisteredView v = rotateApiKeyUseCase.execute(new RotateConsumerApiKeyCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @PostMapping("/{id}/webhook-secret/rotate")
    @RequireRole(SecurityRole.OPERATOR)   // US-08 G2
    ResponseEntity<ApiResponse<WebhookSecretRotatedResponse>> rotateWebhookSecret(@PathVariable UUID id) {
        WebhookSecretRotatedView v = rotateWebhookSecretUseCase.execute(
                new RotateConsumerWebhookSecretCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @PutMapping("/{id}")
    @RequireRole(SecurityRole.OPERATOR)   // US-08 G2
    ResponseEntity<ApiResponse<ConsumerResponse>> update(@PathVariable UUID id,
                                                         @Valid @RequestBody UpdateConsumerRequest req) {
        ConsumerView v = updateConsumerUseCase.execute(ConsumerRestMapper.toCommand(id, req));
        return ResponseEntity.ok(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @DeleteMapping("/{id}")
    @RequireRole(SecurityRole.OPERATOR)   // US-08 G2
    ResponseEntity<ApiResponse<ConsumerResponse>> deactivate(@PathVariable UUID id) {
        ConsumerView v = deactivateConsumerUseCase.execute(new DeactivateConsumerCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<ConsumerResponse>> get(@PathVariable UUID id) {
        ConsumerView v = getConsumerUseCase.execute(new GetConsumerQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(ConsumerRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<ConsumerSummaryResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ConsumerStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<ConsumerSummaryView> paged = listConsumersUseCase.execute(
                new ListConsumersQuery(tenantId, keyword, status, page, pageSize));
        List<ConsumerSummaryResponse> items = paged.items().stream()
                .map(ConsumerRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
