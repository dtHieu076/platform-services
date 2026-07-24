package com.workflowplatform.core.message;

import com.workflowplatform.core.message.dto.PublishMessageRequest;
import com.workflowplatform.core.message.dto.PublishMessageResponse;

/**
 * Service contract for BPMN message publishing (US-073).
 *
 * <p>Implementation is a thin orchestrator on top of
 * {@code ZeebeCommandService.publishMessage} — the real messaging
 * semantics (correlation, TTL, idempotency) live in Zeebe itself.
 */
public interface MessageService {

    /**
     * Publishes a message via Zeebe.
     *
     * @param environment the environment header ("dev" / "staging" / ...);
     *                    used for scoping the audit log entry
     * @param request     validated request body
     * @return the Zeebe-generated message key and publish timestamp
     */
    PublishMessageResponse publish(String environment, PublishMessageRequest request);
}