package com.workflowplatform.core.inboundwebhook.service;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Resolve base URL công khai của Platform để build webhook endpoint URL.
 *
 * <p><b>Thứ tự ưu tiên:</b>
 *
 * <ol>
 *   <li>{@code X-Forwarded-Host} + {@code X-Forwarded-Proto} từ request header (khi {@code
 *       trust-forwarded-headers=true})
 *   <li>Config {@code platform.inbound-webhook.public-base-url}
 *   <li>Header (không trust) — fallback cuối với warning log
 * </ol>
 *
 * <p><b>Security:</b> KHÔNG bật {@code trust-forwarded-headers} khi platform expose trực tiếp ra
 * internet. Attacker có thể spoof {@code X-Forwarded-Host} để lừa admin copy URL độc → PayOS gửi
 * webhook signed đến server của attacker.
 */
@Component
public class WebhookPublicUrlResolver {

  private static final Logger log = LoggerFactory.getLogger(WebhookPublicUrlResolver.class);

  private final String fallbackBaseUrl;
  private final boolean trustForwardedHeaders;

  public WebhookPublicUrlResolver(
      @Value("${platform.inbound-webhook.public-base-url:}") String fallbackBaseUrl,
      @Value("${platform.inbound-webhook.trust-forwarded-headers:false}")
          boolean trustForwardedHeaders) {
    this.fallbackBaseUrl = fallbackBaseUrl;
    this.trustForwardedHeaders = trustForwardedHeaders;

    if (!trustForwardedHeaders && (fallbackBaseUrl == null || fallbackBaseUrl.isBlank())) {
      log.warn(
          "webhook_public_url_resolver_unconfigured — set public-base-url "
              + "or enable trust-forwarded-headers");
    }
  }

  /**
   * Resolve base URL cho request hiện tại.
   *
   * @return base URL không có trailing slash (vd {@code https://abc.ngrok.io})
   * @throws IllegalStateException nếu không xác định được URL
   */
  public String resolve() {
    // 1. Header (ưu tiên) khi trust được bật
    if (trustForwardedHeaders) {
      String fromHeader = readFromRequest();
      if (fromHeader != null) {
        return fromHeader;
      }
    }

    // 2. Config fallback
    if (fallbackBaseUrl != null && !fallbackBaseUrl.isBlank()) {
      return normalize(fallbackBaseUrl);
    }

    // 3. Header (không trust) — fallback cuối, có log warning
    String fromHeader = readFromRequest();
    if (fromHeader != null) {
      log.warn(
          "webhook_public_url_from_untrusted_header url={} — "
              + "enable trust-forwarded-headers only behind trusted proxy",
          fromHeader);
      return fromHeader;
    }

    throw new IllegalStateException(
        "Cannot resolve public base URL — set platform.inbound-webhook.public-base-url "
            + "or enable trust-forwarded-headers (behind trusted proxy)");
  }

  private String readFromRequest() {
    try {
      var attrs = RequestContextHolder.getRequestAttributes();
      if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
        return null;
      }
      HttpServletRequest request = servletAttrs.getRequest();

      String host = firstHeaderValue(request.getHeader("X-Forwarded-Host"));
      if (host == null) {
        host = firstHeaderValue(request.getHeader("Host"));
      }
      if (host == null || host.isBlank()) {
        return null;
      }

      String proto = firstHeaderValue(request.getHeader("X-Forwarded-Proto"));
      if (proto == null) {
        proto = request.getScheme();
      }
      if (proto == null || proto.isBlank()) {
        proto = "http";
      }

      return proto.toLowerCase() + "://" + host.toLowerCase();
    } catch (RuntimeException e) {
      log.debug("webhook_public_url_read_request_failed error={}", e.getMessage());
      return null;
    }
  }

  /**
   * Lấy giá trị đầu tiên khi header có nhiều giá trị (proxy chain). Vd {@code "abc.ngrok.io,
   * internal.lb"} → {@code "abc.ngrok.io"}.
   */
  private static String firstHeaderValue(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    int comma = raw.indexOf(',');
    String first = comma > 0 ? raw.substring(0, comma) : raw;
    String trimmed = first.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private static String normalize(String url) {
    return url.endsWith("/") ? url.substring(0, url.length() - 1) : url.trim();
  }
}
