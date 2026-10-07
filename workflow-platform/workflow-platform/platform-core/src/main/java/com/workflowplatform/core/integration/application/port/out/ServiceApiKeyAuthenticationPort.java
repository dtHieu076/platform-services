package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.result.AuthenticatedService;
import java.util.Optional;

/**
 * Port xác thực API key của Service vệ tinh.
 *
 * <p>Jobgateway dùng port này để xác định Service identity trước khi đăng ký Worker. Trả về {@link
 * Optional#empty()} khi API key không hợp lệ hoặc Service không còn khả dụng — adapter ở tầng
 * jobgateway quyết định cách chuyển đổi thành business exception tương ứng.
 */
public interface ServiceApiKeyAuthenticationPort {

  Optional<AuthenticatedService> authenticate(String rawApiKey);
}
