package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.CreateNotificationChannelRequest;
import com.workflowplatform.core.alert.dto.NotificationChannelResponse;
import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Notification Channel management (UC-57).
 */
@RestController
@RequestMapping("/api/v1/notification-channels")
@RequiredArgsConstructor
@Tag(name = "Notification Channel", description = "APIs for configuring outbound alert channels (email, Slack, webhook)")
public class NotificationChannelController {

    private final NotificationChannelService notificationChannelService;

    @Operation(summary = "Create a notification channel", description = "UC-57: register a new outbound channel for alert delivery")
    @PostMapping
    public ResponseEntity<ApiResponse<NotificationChannelResponse>> create(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody CreateNotificationChannelRequest request) {
        NotificationChannelResponse response = notificationChannelService.create(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List notification channels", description = "UC-57: list configured notification channels")
    @GetMapping
    public ResponseEntity<PageResponse<NotificationChannelResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        PageResponse<NotificationChannelResponse> response = notificationChannelService.list(environment, page,
                pageSize);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Test a notification channel", description = "UC-57: send a test notification to verify the channel configuration")
    @PostMapping("/{id}/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> test(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        Map<String, Object> response = notificationChannelService.test(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}