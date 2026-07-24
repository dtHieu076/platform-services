package com.workflowplatform.sdk.client.signal;

import com.workflowplatform.sdk.dto.signal.BroadcastSignalRequest;
import com.workflowplatform.sdk.dto.signal.BroadcastSignalResponse;

/**
 * Signal broadcasting API surface (US-074).
 *
 * <p>
 * Accessed via {@code client.signal()}. Used for one-to-many
 * notifications: every process instance currently subscribed to the
 * signal name receives it simultaneously. Unlike messages, signals do
 * not have a correlation key and are not retained past the moment of
 * broadcast (BR-049).
 *
 * <p>
 * <b>NOTE:</b> the backend endpoint {@code POST /signals/broadcast}
 * is not yet implemented at the time this SDK API was designed. See
 * the analogous note on {@code MessageOperations}.
 */
public interface SignalOperations {

    /**
     * Broadcasts a signal to every currently-active subscriber.
     *
     * @param request non-null; {@code name} is mandatory
     */
    BroadcastSignalResponse broadcast(BroadcastSignalRequest request);
}