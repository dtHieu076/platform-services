package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.AnalyzeDefinitionVersionImpactCommand;
import com.reportplatform.core.reportdefinition.application.view.DefinitionVersionImpactView;

public interface AnalyzeDefinitionVersionImpactUseCase {
    DefinitionVersionImpactView execute(AnalyzeDefinitionVersionImpactCommand command);
}
