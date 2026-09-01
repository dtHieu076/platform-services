package com.workflowplatform.core.notification.interfaces.rest.mapper;

import com.workflowplatform.core.notification.application.command.CreateAlertRuleCommand;
import com.workflowplatform.core.notification.application.command.UpdateAlertRuleCommand;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;
import com.workflowplatform.core.notification.application.view.AlertRuleView;
import com.workflowplatform.core.notification.interfaces.rest.request.CreateAlertRuleRequest;
import com.workflowplatform.core.notification.interfaces.rest.request.UpdateAlertRuleRequest;
import com.workflowplatform.core.notification.interfaces.rest.response.AlertRulePageResponse;
import com.workflowplatform.core.notification.interfaces.rest.response.AlertRuleResponse;
import java.util.UUID;

public final class AlertRuleRestMapper {
    public CreateAlertRuleCommand toCommand(String environment, CreateAlertRuleRequest r) { return new CreateAlertRuleCommand(environment, r.name(), r.metricType(), r.comparisonOperator(), r.thresholdValue(), r.windowMinutes(), r.notificationChannelIds(), r.ownerTeamId(), r.enabled(), r.extraFilters()); }
    public UpdateAlertRuleCommand toCommand(String environment, UUID id, UpdateAlertRuleRequest r) { return new UpdateAlertRuleCommand(environment, id, r.name(), r.metricType(), r.comparisonOperator(), r.thresholdValue(), r.windowMinutes(), r.notificationChannelIds(), r.ownerTeamId(), r.enabled(), r.extraFilters()); }
    public AlertRuleResponse toResponse(AlertRuleView v) { return new AlertRuleResponse(v); }
    public AlertRulePageResponse toResponse(AlertRulePageView v) { return new AlertRulePageResponse(v); }
}
