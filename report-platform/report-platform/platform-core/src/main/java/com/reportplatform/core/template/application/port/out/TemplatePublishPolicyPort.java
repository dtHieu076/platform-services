package com.reportplatform.core.template.application.port.out;

/**
 * US-009 S6: policy môi trường "bắt buộc test render trước khi publish".
 * Adapter đọc từ platform_config (dynamic, không cần deploy lại).
 */
public interface TemplatePublishPolicyPort {
    boolean requireTestRenderBeforePublish();
}
