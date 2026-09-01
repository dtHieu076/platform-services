package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionByIdQuery;
import com.workflowplatform.core.processdefinition.application.query.GetProcessDefinitionVersionQuery;
import com.workflowplatform.core.processdefinition.application.query.ListProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.query.LookupProcessDefinitionsQuery;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionLookupView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionPageView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;

import java.util.List;

/**
 * Outbound Port cho các truy vấn Read Model của Process Definition.
 */
public interface ProcessDefinitionQueryPort {
    ProcessDefinitionPageView list(ListProcessDefinitionsQuery query);
    ProcessDefinitionDetailView detail(GetProcessDefinitionByIdQuery query);
    ProcessDefinitionVersionView version(GetProcessDefinitionVersionQuery query);
    List<ProcessDefinitionLookupView> lookup(LookupProcessDefinitionsQuery query);
}