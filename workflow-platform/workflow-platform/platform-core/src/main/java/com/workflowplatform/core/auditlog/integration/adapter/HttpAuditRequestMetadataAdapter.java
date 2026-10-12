package com.workflowplatform.core.auditlog.integration.adapter;

import com.workflowplatform.core.auditlog.integration.AuditRequestMetadataPort;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public final class HttpAuditRequestMetadataAdapter implements AuditRequestMetadataPort {

  @Override
  public Metadata currentMetadata() {
    var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

    if (attrs == null) {
      return new Metadata(null, null, null);
    }
    HttpServletRequest request = attrs.getRequest();

    return new Metadata(
        firstNonBlank(request.getHeader("X-Forwarded-For"), request.getRemoteAddr()),
        request.getHeader("User-Agent"),
        request.getHeader("X-Request-Id"));
  }

  private String firstNonBlank(String first, String fallback) {
    return first == null || first.isBlank() ? fallback : first.split(",")[0].trim();
  }
}
