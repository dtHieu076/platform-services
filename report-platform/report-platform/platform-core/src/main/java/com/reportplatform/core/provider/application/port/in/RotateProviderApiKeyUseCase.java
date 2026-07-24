package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.RotateProviderApiKeyCommand;
import com.reportplatform.core.provider.application.view.ProviderRegisteredView;

public interface RotateProviderApiKeyUseCase {
    ProviderRegisteredView execute(RotateProviderApiKeyCommand command);
}
