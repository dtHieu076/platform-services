package com.reportplatform.core.incomingdata.application.command;

import java.util.UUID;

public record MarkConsumedCommand(UUID incomingDataId) {}
