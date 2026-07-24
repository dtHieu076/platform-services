package com.reportplatform.core.job.application.command;

import java.util.UUID;

public record DiscardDeadLetterCommand(UUID deadLetterId) {}
