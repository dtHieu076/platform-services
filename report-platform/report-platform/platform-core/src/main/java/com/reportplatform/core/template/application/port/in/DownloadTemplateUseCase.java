package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.query.DownloadTemplateQuery;
import com.reportplatform.core.template.application.view.TemplateContentView;

public interface DownloadTemplateUseCase {
    TemplateContentView execute(DownloadTemplateQuery query);
}
