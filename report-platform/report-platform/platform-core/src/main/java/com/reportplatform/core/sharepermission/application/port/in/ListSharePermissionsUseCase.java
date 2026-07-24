package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.query.ListSharePermissionsQuery;
import com.reportplatform.core.sharepermission.application.view.PageView;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

public interface ListSharePermissionsUseCase {
    PageView<SharePermissionView> execute(ListSharePermissionsQuery query);
}
