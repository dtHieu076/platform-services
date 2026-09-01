package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ListServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListServiceProcessPermissionsUseCase implements ListServiceProcessPermissionsUseCase {
    private final ListServiceProcessPermissionsUseCase delegate;
    public TransactionalListServiceProcessPermissionsUseCase(ListServiceProcessPermissionsUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true)
    public List<ServiceProcessPermissionView> execute(ListServiceProcessPermissionsQuery query) { return delegate.execute(query); }
}
