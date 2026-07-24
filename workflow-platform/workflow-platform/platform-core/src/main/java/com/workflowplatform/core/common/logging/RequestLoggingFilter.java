package com.workflowplatform.core.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !(uri.startsWith("/api/") || uri.startsWith("/actuator"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        long start = System.currentTimeMillis();

        // 1. Bọc request và response để có thể cache lại body
        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);

        String method = requestWrapper.getMethod();
        String uri = requestWrapper.getRequestURI();
        String query = requestWrapper.getQueryString();
        String fullPath = query == null ? uri : uri + "?" + query;
        String env = requestWrapper.getHeader("X-Environment");

        log.info("[HTTP_REQ] {} {} X-Environment={}", method, fullPath, env);

        try {
            // Cho phép request đi tiếp vào Controller để xử lý
            filterChain.doFilter(requestWrapper, responseWrapper);
        } finally {
            long ms = System.currentTimeMillis() - start;

            // 2. Lấy Body ra sau khi Controller đã xử lý xong
            String requestBody = getRequestBody(requestWrapper);
            String responseBody = getResponseBody(responseWrapper);

            log.info("[HTTP_RES] {} {} status={} duration={}ms | REQ_BODY: {} | RES_BODY: {}",
                    method, fullPath, responseWrapper.getStatus(), ms, requestBody, responseBody);

            // 3. QUAN TRỌNG: Phải copy nội dung từ cache ngược lại response gốc để trả về
            // cho Client (FE)
            responseWrapper.copyBodyToResponse();
        }
    }

    private String getRequestBody(ContentCachingRequestWrapper wrapper) {
        byte[] buf = wrapper.getContentAsByteArray();
        if (buf.length > 0) {
            return new String(buf, 0, buf.length, StandardCharsets.UTF_8);
        }
        return "[empty]";
    }

    private String getResponseBody(ContentCachingResponseWrapper wrapper) {
        byte[] buf = wrapper.getContentAsByteArray();
        if (buf.length > 0) {
            return new String(buf, 0, buf.length, StandardCharsets.UTF_8);
        }
        return "[empty]";
    }
}