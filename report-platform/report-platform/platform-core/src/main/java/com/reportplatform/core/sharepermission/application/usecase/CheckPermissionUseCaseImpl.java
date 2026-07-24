package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.port.in.CheckPermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionReadModel;
import com.reportplatform.core.sharepermission.application.query.CheckPermissionQuery;

import java.util.Objects;

public final class CheckPermissionUseCaseImpl implements CheckPermissionUseCase {

    private final SharePermissionReadModel readModel;

    public CheckPermissionUseCaseImpl(SharePermissionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public boolean execute(CheckPermissionQuery q) {
        return readModel.hasPermission(Objects.requireNonNull(q, "query"));
    }
}
