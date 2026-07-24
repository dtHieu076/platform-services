package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.command.AuthenticateProviderCommand;
import com.reportplatform.core.provider.application.view.AuthenticatedProviderView;

/**
 * Dùng bởi security filter — verify raw apiKey → trả về authenticated view.
 * Throw InvalidProviderApiKeyException nếu không hợp lệ hoặc provider INACTIVE.
 */
public interface AuthenticateProviderUseCase {
    AuthenticatedProviderView execute(AuthenticateProviderCommand command);
}
