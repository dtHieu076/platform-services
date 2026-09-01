package com.workflowplatform.core.integration.interfaces.rest.request;

import java.util.Set;

public record ReplaceServiceTopicPermissionsRequest(Set<String> topicNames, String reason) {}
