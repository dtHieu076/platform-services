package com.reportplatform.core.admin.application.usecase;

import com.reportplatform.core.admin.application.port.in.GetAdminUseCase;
import com.reportplatform.core.admin.application.port.out.AdminReadModel;
import com.reportplatform.core.admin.application.query.GetAdminQuery;
import com.reportplatform.core.admin.application.view.AdminView;
import com.reportplatform.core.admin.domain.exception.AdminNotFoundException;
import com.reportplatform.core.admin.domain.model.AdminId;

import java.util.Objects;

public final class GetAdminUseCaseImpl implements GetAdminUseCase {

    private final AdminReadModel readModel;

    public GetAdminUseCaseImpl(AdminReadModel rm) { this.readModel = Objects.requireNonNull(rm); }

    @Override
    public AdminView execute(GetAdminQuery query) {
        Objects.requireNonNull(query, "query");
        AdminId id = AdminId.of(query.adminId());
        return readModel.findDetail(id).orElseThrow(() -> new AdminNotFoundException(id));
    }
}
