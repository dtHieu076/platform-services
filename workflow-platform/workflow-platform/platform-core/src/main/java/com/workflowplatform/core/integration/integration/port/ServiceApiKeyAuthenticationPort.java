package com.workflowplatform.core.integration.integration.port;

import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import java.util.Optional;

/**
 * Port xác thực API key của Service vệ tinh.
 *
 * <p>Jobgateway dùng port này để xác định Service identity trước khi đăng ký Worker. Trả về {@link
 * Optional#empty()} khi API key không hợp lệ hoặc Service không còn khả dụng.
 */
public interface ServiceApiKeyAuthenticationPort {

    Optional<AuthenticatedServiceResponse> authenticate(String rawApiKey);
}
