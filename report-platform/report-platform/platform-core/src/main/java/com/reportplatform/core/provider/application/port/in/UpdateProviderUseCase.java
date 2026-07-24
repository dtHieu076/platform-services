package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.UpdateProviderCommand;
import com.reportplatform.core.provider.application.view.ProviderView;

public interface UpdateProviderUseCase {
    ProviderView execute(UpdateProviderCommand command);
}
