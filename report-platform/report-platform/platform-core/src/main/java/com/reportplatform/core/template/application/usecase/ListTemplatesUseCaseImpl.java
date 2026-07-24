package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.port.in.ListTemplatesUseCase;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.query.ListTemplatesQuery;
import com.reportplatform.core.template.application.view.PageView;
import com.reportplatform.core.template.application.view.TemplateSummaryView;

import java.util.Objects;

public final class ListTemplatesUseCaseImpl implements ListTemplatesUseCase {
    private final TemplateReadModel readModel;
    public ListTemplatesUseCaseImpl(TemplateReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public PageView<TemplateSummaryView> execute(ListTemplatesQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
