package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;

public interface ListTemplatesUseCase {
    PageView<TemplateSummaryView> execute(ListTemplatesQuery query);
}
