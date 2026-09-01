package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;

public interface ListServiceTopicPermissionsUseCase {
    List<ServiceTopicPermissionView> execute(ListServiceTopicPermissionsQuery query);
}
