package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceSummaryUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceSummaryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;

public final class GetProcessInstanceSummaryHandler implements GetProcessInstanceSummaryUseCase { private final ProcessInstanceQueryPort query; public GetProcessInstanceSummaryHandler(ProcessInstanceQueryPort query) { this.query=query; } public ProcessInstanceSummaryView execute(GetProcessInstanceSummaryQuery input) { return query.summary(input); } }
