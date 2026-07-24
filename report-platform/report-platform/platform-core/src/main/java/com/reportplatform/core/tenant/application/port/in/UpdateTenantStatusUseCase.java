package com.reportplatform.core.tenant.application.port.in;

import com.reportplatform.core.tenant.application.command.UpdateTenantStatusCommand;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

public interface UpdateTenantStatusUseCase {
    TenantDetailView execute(UpdateTenantStatusCommand command);
}
