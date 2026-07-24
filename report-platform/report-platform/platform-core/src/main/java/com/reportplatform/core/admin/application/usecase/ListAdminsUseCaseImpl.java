package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.port.in.ListAdminsUseCase;
import com.reportplatform.core.admin.application.port.out.AdminReadModel;
import com.reportplatform.core.admin.application.query.ListAdminsQuery;
import com.reportplatform.core.admin.application.view.AdminSummaryView;
import com.reportplatform.core.admin.application.view.PageView;

import java.util.Objects;

public final class ListAdminsUseCaseImpl implements ListAdminsUseCase {

    private final AdminReadModel readModel;

    public ListAdminsUseCaseImpl(AdminReadModel rm) { this.readModel = Objects.requireNonNull(rm); }

    @Override
    public PageView<AdminSummaryView> execute(ListAdminsQuery query) {
        return readModel.search(Objects.requireNonNull(query, "query"));
    }
}
