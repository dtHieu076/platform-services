package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;

public interface ListServiceProcessPermissionsUseCase {
    List<ServiceProcessPermissionView> execute(ListServiceProcessPermissionsQuery query);
}
