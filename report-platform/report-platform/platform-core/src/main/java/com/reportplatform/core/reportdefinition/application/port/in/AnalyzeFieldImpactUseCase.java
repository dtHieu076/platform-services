package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeFieldImpactCommand;
import com.reportplatform.core.reportdefinition.application.view.FieldImpactView;

public interface AnalyzeFieldImpactUseCase {
    FieldImpactView execute(AnalyzeFieldImpactCommand command);
}
