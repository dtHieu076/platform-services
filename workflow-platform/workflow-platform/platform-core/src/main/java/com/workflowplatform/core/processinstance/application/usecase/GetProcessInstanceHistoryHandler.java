package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceHistoryUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceHistoryQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;

public final class GetProcessInstanceHistoryHandler implements GetProcessInstanceHistoryUseCase { private final ProcessInstanceHistoryQueryPort query; public GetProcessInstanceHistoryHandler(ProcessInstanceHistoryQueryPort query) { this.query=query; } public ProcessInstanceHistoryView execute(GetProcessInstanceHistoryQuery input) { return query.history(input); } }
