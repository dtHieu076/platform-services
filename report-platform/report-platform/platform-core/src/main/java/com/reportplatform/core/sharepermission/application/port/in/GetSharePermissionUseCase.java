package com.reportplatform.core.sharepermission.application.port.in;

import com.reportplatform.core.sharepermission.application.query.GetSharePermissionQuery;
import com.reportplatform.core.sharepermission.application.view.SharePermissionView;

public interface GetSharePermissionUseCase {
    SharePermissionView execute(GetSharePermissionQuery query);
}
