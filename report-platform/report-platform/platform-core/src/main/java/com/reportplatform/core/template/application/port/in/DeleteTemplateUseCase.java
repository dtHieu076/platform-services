package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.DeleteTemplateCommand;

public interface DeleteTemplateUseCase {
    void execute(DeleteTemplateCommand command);
}
