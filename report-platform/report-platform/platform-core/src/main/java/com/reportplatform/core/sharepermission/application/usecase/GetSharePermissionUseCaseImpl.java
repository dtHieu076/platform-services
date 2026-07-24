package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.port.in.GetSharePermissionUseCase;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionReadModel;
import com.reportplatform.core.sharepermission.application.query.GetSharePermissionQuery;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.exception.SharePermissionNotFoundException;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.util.Objects;

public final class GetSharePermissionUseCaseImpl implements GetSharePermissionUseCase {

    private final SharePermissionReadModel readModel;

    public GetSharePermissionUseCaseImpl(SharePermissionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public SharePermissionView execute(GetSharePermissionQuery q) {
        Objects.requireNonNull(q, "query");
        SharePermissionId id = SharePermissionId.of(q.permissionId());
        return readModel.findDetail(id).orElseThrow(() -> new SharePermissionNotFoundException(id));
    }
}
