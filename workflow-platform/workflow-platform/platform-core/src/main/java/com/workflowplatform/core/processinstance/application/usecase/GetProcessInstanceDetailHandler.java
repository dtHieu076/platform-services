package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;

public final class GetProcessInstanceDetailHandler implements GetProcessInstanceDetailUseCase { private final ProcessInstanceQueryPort query; public GetProcessInstanceDetailHandler(ProcessInstanceQueryPort query) { this.query=query; } public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery input) { return query.detail(input); } }
