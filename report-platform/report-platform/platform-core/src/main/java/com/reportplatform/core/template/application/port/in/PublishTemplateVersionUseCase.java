package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.PublishTemplateVersionCommand;
import com.reportplatform.core.template.application.view.TemplateView;

public interface PublishTemplateVersionUseCase {
    TemplateView execute(PublishTemplateVersionCommand command);
}
