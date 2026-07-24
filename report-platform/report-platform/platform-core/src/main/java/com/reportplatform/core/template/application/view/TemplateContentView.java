package com.reportplatform.core.template.application.view;

import java.util.UUID;

/**
 * Trả về khi download JRXML.
 * {@code content} = byte array của file JRXML.
 */
public record TemplateContentView(
        UUID templateId,
        String templateCode,
        String checksum,
        byte[] content
) {}
