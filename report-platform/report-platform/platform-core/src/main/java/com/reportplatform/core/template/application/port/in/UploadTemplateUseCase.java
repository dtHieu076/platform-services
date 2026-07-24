package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.UploadTemplateCommand;
import com.reportplatform.core.template.application.view.TemplateView;

public interface UploadTemplateUseCase {
    TemplateView execute(UploadTemplateCommand command);
}
