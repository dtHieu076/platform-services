package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.query.GetAdminQuery;
import com.reportplatform.core.admin.application.view.AdminView;

public interface GetAdminUseCase {
    AdminView execute(GetAdminQuery query);
}
