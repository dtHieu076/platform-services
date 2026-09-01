package com.workflowplatform.core.bpmnevent.interfaces.rest.response;

import java.time.Instant;

public record BroadcastSignalResponse(Instant broadcastedAt) {
}
