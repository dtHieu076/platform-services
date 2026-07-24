package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.query.GetVersionQuery;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface GetVersionUseCase {
    VersionView execute(GetVersionQuery query);
}
