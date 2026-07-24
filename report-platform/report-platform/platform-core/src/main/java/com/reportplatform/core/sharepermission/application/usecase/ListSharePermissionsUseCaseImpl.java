package com.reportplatform.core.sharepermission.application.usecase;

import com.reportplatform.core.sharepermission.application.port.in.ListSharePermissionsUseCase;
import com.reportplatform.core.sharepermission.application.port.out.SharePermissionReadModel;
import com.reportplatform.core.sharepermission.application.query.ListSharePermissionsQuery;
import com.reportplatform.core.sharepermission.application.view.PageView;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

import java.util.Objects;

public final class ListSharePermissionsUseCaseImpl implements ListSharePermissionsUseCase {

    private final SharePermissionReadModel readModel;

    public ListSharePermissionsUseCaseImpl(SharePermissionReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public PageView<SharePermissionView> execute(ListSharePermissionsQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
