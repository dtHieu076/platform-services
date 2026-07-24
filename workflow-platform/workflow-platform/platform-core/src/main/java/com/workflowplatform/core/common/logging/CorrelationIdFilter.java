package com.workflowplatform.core.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE) // Đảm bảo Filter chạy đầu tiên, trước cả Spring Security
public class CorrelationIdFilter extends OncePerRequestFilter {

    private static final String HEADER_NAME = "X-Correlation-ID";
    private static final String MDC_KEY = "correlationId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String correlationId = request.getHeader(HEADER_NAME);

        // Nếu client không gửi (hoặc gọi trực tiếp API), tự sinh mã định danh hệ thống
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = "REQ-BE-SYS-" + UUID.randomUUID().toString().substring(0, 8);
        }

        // Đẩy vào MDC của Slf4j để các dòng log của luồng này tự động đính kèm ID
        MDC.put(MDC_KEY, correlationId);

        // Trả ngược lại Header cho Client để tiện đối chiếu và gỡ lỗi
        response.setHeader(HEADER_NAME, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            // Giải phóng luồng tránh ô nhiễm dữ liệu chéo giữa các request
            MDC.remove(MDC_KEY);
        }
    }
}