package com.reportplatform.core.admin.application.port.out;

import com.reportplatform.core.admin.application.query.ListAdminsQuery;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.application.view.PageView;
import com.reportplatform.core.admin.domain.model.AdminId;

import java.util.Optional;

public interface AdminReadModel {
    Optional<AdminView> findDetail(AdminId id);
    PageView<AdminSummaryView> search(ListAdminsQuery query);
}
