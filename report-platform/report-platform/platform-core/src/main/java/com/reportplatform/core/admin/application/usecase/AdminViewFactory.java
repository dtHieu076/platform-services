package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.domain.model.Admin;

final class AdminViewFactory {
    private AdminViewFactory() {}
    static AdminView of(Admin a) {
        return new AdminView(
                a.id().value(),
                a.username().value(),
                a.displayName(),
                a.role(),
                a.tenantId() == null ? null : a.tenantId().value(),
                a.status(),
                null, null
        );
    }
}
