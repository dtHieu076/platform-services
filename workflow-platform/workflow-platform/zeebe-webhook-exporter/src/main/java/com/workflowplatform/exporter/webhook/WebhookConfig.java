package com.workflowplatform.exporter.webhook;

/**
 * Cấu hình cho Webhook Exporter.
 * Đọc từ Zeebe application.yaml qua Context.getConfiguration().instantiate().
 *
 * Ví dụ cấu hình trong Zeebe:
 *   zeebe:
 *     broker:
 *       exporters:
 *         webhook:
 *           className: com.workflowplatform.exporter.webhook.WebhookExporter
 *           jarPath: /opt/zeebe/exporters/zeebe-webhook-exporter.jar
 *           args:
 *             url: http://backend:8080/api/v1/ingest
 *             secret: ${WEBHOOK_SECRET}
 */
public class WebhookConfig {
    private String url;
    private String secret;

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
}
