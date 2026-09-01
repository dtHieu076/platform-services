package com.workflowplatform.core.topic.application.port.out;

import java.util.UUID;

public interface TopicEnvironmentPort {
    UUID resolve(String environment);
}
