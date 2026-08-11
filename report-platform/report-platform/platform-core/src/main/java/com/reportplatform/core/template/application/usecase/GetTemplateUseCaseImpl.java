package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.template.application.port.in.GetTemplateUseCase;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.query.GetTemplateQuery;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.model.TemplateId;
import java.util.Objects;

public final class GetTemplateUseCaseImpl implements GetTemplateUseCase {
    private final TemplateReadModel readModel;
    public GetTemplateUseCaseImpl(TemplateReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public TemplateView execute(GetTemplateQuery q) {
        Objects.requireNonNull(q, "query");
        TenantId tenantId = TenantId.of(q.tenantId());
        TemplateId id = TemplateId.of(q.templateId());
        return readModel.findDetail(tenantId, id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
    }
}
