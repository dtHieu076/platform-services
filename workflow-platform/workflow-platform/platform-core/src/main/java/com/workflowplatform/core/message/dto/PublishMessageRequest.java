package com.workflowplatform.core.message.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.Map;

/**
 * Request body for {@code POST /api/v1/messages/publish} (US-073).
 *
 * <p>
 * Publishes a message to Zeebe for correlation with a waiting BPMN
 * Message Event. The Platform validates the auth context and delegates
 * to {@code ZeebeCommandService.publishMessage}.
 *
 * <p>
 * Field semantics:
 * <ul>
 * <li><b>name</b> — required; must match the {@code messageName}
 * declared on the target BPMN Message Event;</li>
 * <li><b>correlationKey</b> — optional; when present, the message is
 * delivered only to instances whose correlation expression
 * evaluates to the same value;</li>
 * <li><b>timeToLive</b> — optional; how long Zeebe keeps the message
 * waiting for a subscriber (null = engine default, typically 1h);</li>
 * <li><b>messageId</b> — optional idempotency key; Zeebe dedupes a
 * second publish with the same messageId.</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublishMessageRequest {

    @NotBlank(message = "Message name is required")
    private String name;

    private String correlationKey;

    private Map<String, Object> variables;

    private Duration timeToLive;

    private String messageId;
}