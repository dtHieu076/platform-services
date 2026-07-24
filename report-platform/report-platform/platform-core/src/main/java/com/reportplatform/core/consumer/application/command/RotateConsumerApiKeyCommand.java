package com.reportplatform.core.consumer.application.command;

import java.util.UUID;

public record RotateConsumerApiKeyCommand(UUID consumerId) {}
