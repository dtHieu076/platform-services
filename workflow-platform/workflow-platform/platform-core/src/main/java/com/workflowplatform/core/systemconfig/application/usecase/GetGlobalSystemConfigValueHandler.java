package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.port.in.GetGlobalSystemConfigValueUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.GlobalSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.query.GetGlobalSystemConfigValueQuery;
import java.util.Optional;

public final class GetGlobalSystemConfigValueHandler implements GetGlobalSystemConfigValueUseCase {
    private final GlobalSystemConfigUseCase delegate;

    public GetGlobalSystemConfigValueHandler(GlobalSystemConfigUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    public Optional<String> execute(GetGlobalSystemConfigValueQuery query) {
        return delegate.getValue(query.configKey());
    }
}
