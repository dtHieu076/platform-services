package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.ReplaceTemplateContentCommand;
import com.reportplatform.core.template.application.view.TemplateView;

public interface ReplaceTemplateContentUseCase {
    TemplateView execute(ReplaceTemplateContentCommand command);
}
