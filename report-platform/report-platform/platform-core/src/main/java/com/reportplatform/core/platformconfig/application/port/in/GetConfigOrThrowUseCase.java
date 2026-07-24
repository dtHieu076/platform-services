package com.reportplatform.core.platformconfig.application.port.in;

import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

/** Dùng ở REST endpoint — throw ConfigKeyNotFoundException nếu không có. */
public interface GetConfigOrThrowUseCase {
    ConfigView execute(GetConfigQuery query);
}
