package com.workflowplatform.core.processdefinition.application.port.in;

import java.util.List;

import com.workflowplatform.core.processdefinition.application.query.ListTagsMasterQuery;
import com.workflowplatform.core.processdefinition.application.view.TagMasterView;

public interface ListTagsMasterUseCase {
    List<TagMasterView> execute(ListTagsMasterQuery input);
}
