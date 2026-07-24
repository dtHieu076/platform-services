package com.reportplatform.core.admin.application.port.in;

import com.reportplatform.core.admin.application.query.ListAdminsQuery;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.PageView;

public interface ListAdminsUseCase {
    PageView<AdminSummaryView> execute(ListAdminsQuery query);
}
