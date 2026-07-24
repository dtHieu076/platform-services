package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.UpdateTemplateMetadataCommand;
import com.reportplatform.core.template.application.view.TemplateView;

public interface UpdateTemplateMetadataUseCase {
    TemplateView execute(UpdateTemplateMetadataCommand command);
}
