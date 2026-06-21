package com.reportplatform.core.consumer;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/consumers")
@RequiredArgsConstructor
public class ConsumerAdminController {

    private final ConsumerService consumerService;

    @PostMapping
    @Operation(summary = "Đăng ký consumer mới cho tenant")
    public ResponseEntity<ApiResponse<ConsumerRegistrationResponse>> registerConsumer(
            @Valid @RequestBody RegisterConsumerRequest request) {
        ConsumerRegistrationResponse response = consumerService.registerConsumer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PostMapping("/{id}/regenerate-key")
    @Operation(summary = "Tạo lại API key cho consumer")
    public ResponseEntity<ApiResponse<ApiKeyIssuedResponse>> regenerateKey(
            @PathVariable UUID id) {
        ApiKeyIssuedResponse response = consumerService.regenerateKey(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
