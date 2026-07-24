package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.RegisterProviderCommand;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;

public interface RegisterProviderUseCase {
    ProviderRegisteredView execute(RegisterProviderCommand command);
}
