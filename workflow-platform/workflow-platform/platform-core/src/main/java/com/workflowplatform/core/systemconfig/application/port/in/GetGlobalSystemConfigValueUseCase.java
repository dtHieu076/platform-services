package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.query.GetGlobalSystemConfigValueQuery;
import java.util.Optional;

public interface GetGlobalSystemConfigValueUseCase {
    Optional<String> execute(GetGlobalSystemConfigValueQuery query);
}
