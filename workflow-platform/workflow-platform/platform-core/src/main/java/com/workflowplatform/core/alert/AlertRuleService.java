package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.AlertRuleResponse;
import com.workflowplatform.core.alert.dto.CreateAlertRuleRequest;
import com.workflowplatform.core.common.response.PageResponse;

import java.util.UUID;

/**
 * Service contract for Alert Rule use cases (UC-56).
 */
public interface AlertRuleService {

    // UC-56: create a new alert rule
    AlertRuleResponse create(String environment, CreateAlertRuleRequest request);

    // UC-56: list alert rules
    PageResponse<AlertRuleResponse> list(String environment, Integer page, Integer pageSize);

    // UC-56: update an existing alert rule
    AlertRuleResponse update(String environment, UUID id, CreateAlertRuleRequest request);

    // UC-56: delete an alert rule
    void delete(String environment, UUID id);
}
