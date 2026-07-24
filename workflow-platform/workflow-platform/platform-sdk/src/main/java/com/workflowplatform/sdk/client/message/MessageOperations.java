package com.workflowplatform.sdk.client.message;

import com.workflowplatform.sdk.dto.message.PublishMessageRequest;
import com.workflowplatform.sdk.dto.message.PublishMessageResponse;

/**
 * Message publishing API surface (US-073).
 *
 * <p>Accessed via {@code client.message()}. Used to trigger BPMN Message
 * Events waiting on a matching correlation key — the standard pattern
 * for async callbacks such as payment gateway responses or approval
 * webhooks.
 *
 * <p><b>NOTE:</b> the backend endpoint {@code POST /messages/publish}
 * is not yet implemented at the time this SDK API was designed. The
 * request/response DTOs already match the expected contract, so client
 * code written against this API will work as soon as the backend ships.
 * Until then, calls will fail with HTTP 404.
 */
public interface MessageOperations {

    /**
     * Publishes a message that Zeebe will attempt to correlate with a
     * BPMN Message Event.
     *
     * @param request non-null; {@code name} is mandatory. When
     *                {@code correlationKey} is null the message is
     *                treated as a within-scope broadcast (rare)
     */
    PublishMessageResponse publish(PublishMessageRequest request);
}