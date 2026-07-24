package com.workflowplatform.core.signal;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.signal.dto.BroadcastSignalRequest;
import com.workflowplatform.core.signal.dto.BroadcastSignalResponse;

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
 * REST controller for BPMN signal broadcasting (US-074).
 *
 * <p>
 * Accessible to both AdminUI users (Bearer JWT) and satellite
 * services (X-Api-Key).
 */
@RestController
@RequestMapping("/api/v1/signals")
@RequiredArgsConstructor
@Tag(name = "Signal", description = "APIs for broadcasting signals to BPMN Signal Events")
public class SignalController {

    private final SignalService signalService;

    @Operation(summary = "Broadcast a signal", description = "US-074: broadcast a signal to every currently-subscribed BPMN Signal Event")
    @PostMapping("/broadcast")
    public ResponseEntity<ApiResponse<BroadcastSignalResponse>> broadcast(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody BroadcastSignalRequest request) {
        BroadcastSignalResponse response = signalService.broadcast(environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}