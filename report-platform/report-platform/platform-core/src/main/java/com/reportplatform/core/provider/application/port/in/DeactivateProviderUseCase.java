package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.DeactivateProviderCommand;
import com.reportplatform.core.provider.application.view.ProviderView;

public interface DeactivateProviderUseCase {
    ProviderView execute(DeactivateProviderCommand command);
}
