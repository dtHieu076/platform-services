package com.workflowplatform.core.message;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.message.dto.PublishMessageRequest;
import com.workflowplatform.core.message.dto.PublishMessageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for BPMN message publishing (US-073).
 *
 * <p>
 * Accessible to both AdminUI users (Bearer JWT) and satellite
 * services (X-Api-Key). The authenticated principal is resolved via
 * the standard security filter chain and audited by
 * {@code MessageServiceImpl}.
 */
@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
@Tag(name = "Message", description = "APIs for publishing messages to BPMN Message Events")
public class MessageController {

    private final MessageService messageService;

    @Operation(summary = "Publish a message", description = "US-073: publish a message to be correlated with a waiting BPMN Message Event")
    @PostMapping("/publish")
    public ResponseEntity<ApiResponse<PublishMessageResponse>> publish(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody PublishMessageRequest request) {
        PublishMessageResponse response = messageService.publish(environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}