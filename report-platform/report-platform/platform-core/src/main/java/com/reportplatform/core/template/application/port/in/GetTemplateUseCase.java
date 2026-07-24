package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.query.GetTemplateQuery;
import com.reportplatform.core.template.application.view.TemplateView;

public interface GetTemplateUseCase {
    TemplateView execute(GetTemplateQuery query);
}
