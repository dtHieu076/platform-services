package com.reportplatform.core.tenant.application.port.in;

import com.reportplatform.core.tenant.application.command.ArchiveTenantCommand;
import com.reportplatform.core.tenant.application.view.TenantDetailView;

public interface ArchiveTenantUseCase {
    TenantDetailView execute(ArchiveTenantCommand command);
}