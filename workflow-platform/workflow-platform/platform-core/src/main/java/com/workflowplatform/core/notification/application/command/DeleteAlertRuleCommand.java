package com.workflowplatform.core.notification.application.command;

import java.util.UUID;

public record DeleteAlertRuleCommand(String environment, UUID alertRuleId) {
}
