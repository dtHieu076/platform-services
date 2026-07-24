package com.reportplatform.core.sharepermission.application.port.out;

import com.reportplatform.core.sharepermission.application.query.CheckPermissionQuery;
import com.reportplatform.core.sharepermission.application.query.ListSharePermissionsQuery;
import com.reportplatform.core.sharepermission.application.view.PageView;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;
import com.reportplatform.core.sharepermission.domain.model.SharePermissionId;

import java.util.Optional;

public interface SharePermissionReadModel {
    Optional<SharePermissionView> findDetail(SharePermissionId id);
    PageView<SharePermissionView> search(ListSharePermissionsQuery query);
    boolean hasPermission(CheckPermissionQuery query);
}
