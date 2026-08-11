package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.ChangeTemplateStatusCommand;
import com.reportplatform.core.template.application.view.TemplateView;

public interface ChangeTemplateStatusUseCase {
    TemplateView execute(ChangeTemplateStatusCommand command);
}
