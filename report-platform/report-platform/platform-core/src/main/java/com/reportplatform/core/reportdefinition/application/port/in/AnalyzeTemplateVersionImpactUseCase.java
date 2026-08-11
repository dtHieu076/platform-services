package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeTemplateVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.view.TemplateVersionImpactView;

public interface AnalyzeTemplateVersionImpactUseCase {
    TemplateVersionImpactView execute(AnalyzeTemplateVersionImpactCommand command);
}
