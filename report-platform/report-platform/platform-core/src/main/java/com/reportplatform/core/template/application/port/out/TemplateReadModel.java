package com.reportplatform.core.template.application.port.out;

import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Optional;

public interface TemplateReadModel {
    Optional<TemplateView> findDetail(TemplateId id);
    PageView<TemplateSummaryView> search(ListTemplatesQuery query);
}
