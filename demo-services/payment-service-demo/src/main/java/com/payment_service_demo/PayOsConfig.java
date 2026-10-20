package com.payment_service_demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.payos.PayOS;

/**
 * Đăng ký PayOS client như 1 Spring bean — inject vào PaymentCreateHandler.
 *
 * <p>Credentials lấy từ my.payos.vn. Nếu chưa cấu hình, app vẫn khởi động
 * (bean vẫn tạo) nhưng handler sẽ fail khi gọi createPaymentLink — giúp
 * debug dễ hơn so với crash lúc startup.
 */
@Configuration
public class PayOsConfig {

    @Bean
    public PayOS payOS(
            @Value("${payos.client-id}") String clientId,
            @Value("${payos.api-key}") String apiKey,
            @Value("${payos.checksum-key}") String checksumKey) {

        if (clientId == null || clientId.isBlank()
                || apiKey == null || apiKey.isBlank()
                || checksumKey == null || checksumKey.isBlank()) {
            throw new IllegalStateException(
                    "PayOS credentials chưa được cấu hình. Set PAYOS_CLIENT_ID, "
                            + "PAYOS_API_KEY, PAYOS_CHECKSUM_KEY qua environment variable.");
        }

        return new PayOS(clientId, apiKey, checksumKey);
    }
}