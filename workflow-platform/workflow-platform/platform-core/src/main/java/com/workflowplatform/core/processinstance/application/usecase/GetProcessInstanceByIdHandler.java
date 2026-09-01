package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceByIdUseCase;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceByIdQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public final class GetProcessInstanceByIdHandler implements GetProcessInstanceByIdUseCase { private final ProcessInstanceQueryPort query; public GetProcessInstanceByIdHandler(ProcessInstanceQueryPort query) { this.query=query; } public ProcessInstanceView execute(GetProcessInstanceByIdQuery input) { return query.get(input); } }
