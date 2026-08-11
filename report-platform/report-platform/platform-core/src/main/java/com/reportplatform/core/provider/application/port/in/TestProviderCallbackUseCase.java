package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.TestProviderCallbackCommand;
import com.reportplatform.core.provider.application.view.CallbackTestResultView;

public interface TestProviderCallbackUseCase {
    CallbackTestResultView execute(TestProviderCallbackCommand command);
}
