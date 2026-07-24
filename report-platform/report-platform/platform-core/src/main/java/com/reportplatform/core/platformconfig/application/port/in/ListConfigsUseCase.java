package com.reportplatform.core.platformconfig.application.port.in;

import com.reportplatform.core.platformconfig.application.query.ListConfigsQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.application.view.PageView;

public interface ListConfigsUseCase {
    PageView<ConfigView> execute(ListConfigsQuery query);
}
