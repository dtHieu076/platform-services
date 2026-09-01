package com.workflowplatform.core.bpmnevent.interfaces.rest.request;

import java.util.Map;

public record BroadcastSignalRequest(String name, Map<String, Object> variables) {
}
