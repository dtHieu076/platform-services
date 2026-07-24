package com.workflowplatform.core.signal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request body for {@code POST /api/v1/signals/broadcast} (US-074).
 *
 * <p>
 * Broadcasts a signal to every currently-subscribed BPMN Signal
 * Event across all deployed process definitions. Unlike messages,
 * signals are fire-and-forget: they are NOT retained past the moment
 * of broadcast, and instances subscribing after the broadcast do NOT
 * receive them (BR-049).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BroadcastSignalRequest {

    @NotBlank(message = "Signal name is required")
    private String name;

    private Map<String, Object> variables;
}