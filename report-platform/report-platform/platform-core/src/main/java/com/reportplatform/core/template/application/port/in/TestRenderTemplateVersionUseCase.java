package com.reportplatform.core.template.application.port.in;

import com.reportplatform.core.template.application.command.TestRenderTemplateVersionCommand;
import com.reportplatform.core.template.application.view.TestRenderResultView;

public interface TestRenderTemplateVersionUseCase {
    TestRenderResultView execute(TestRenderTemplateVersionCommand command);
}
