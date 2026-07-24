package com.reportplatform.core.tenant.application.port.in;

import com.reportplatform.core.tenant.application.command.CreateTenantCommand;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

public interface CreateTenantUseCase {
    TenantDetailView execute(CreateTenantCommand command);
}
