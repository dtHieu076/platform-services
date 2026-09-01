package com.workflowplatform.core.processdefinition.application.port.in;

import java.util.List;

import com.workflowplatform.core.processdefinition.application.query.ListReferencedTopicsQuery;
import com.workflowplatform.core.processdefinition.application.view.ReferencedTopicView;

public interface ListReferencedTopicsUseCase {
    List<ReferencedTopicView> execute(ListReferencedTopicsQuery input);
}
