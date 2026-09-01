package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.ListProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;

public final class ListProcessInstancesHandler implements ListProcessInstancesUseCase { private final ProcessInstanceQueryPort query; public ListProcessInstancesHandler(ProcessInstanceQueryPort query) { this.query=query; } public ProcessInstancePageView execute(ListProcessInstancesQuery input) { return query.list(input); } }
